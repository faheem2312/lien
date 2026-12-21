package com.lien.identity.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.lien.identity.api.AuthDtos.*;
import com.lien.identity.domain.Account;
import com.lien.identity.domain.Role;
import com.lien.identity.repository.AccountRepository;
import com.lien.identity.security.JwtService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AccountRepository accountRepository;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtService = new JwtService("test_only_jwt_secret_key_must_be_32_bytes_plus!", 3600);
        authService = new AuthService(accountRepository, passwordEncoder, jwtService);
    }

    @Test
    void registerBlocksAdminRole() {
        var req = new RegisterRequest("evil@lien.local", "Evil User", "Password123", Role.ADMIN);
        var ex = assertThrows(ResponseStatusException.class, () -> authService.register(req));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verify(accountRepository, never()).save(any());
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(accountRepository.existsByEmail("alice@lien.local")).thenReturn(true);
        var req = new RegisterRequest("Alice@lien.local", "Alice", "Password123", Role.CUSTOMER);
        var ex = assertThrows(ResponseStatusException.class, () -> authService.register(req));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void registerSuccessReturnsJwt() {
        when(accountRepository.existsByEmail("alice@lien.local")).thenReturn(false);
        var req = new RegisterRequest("alice@lien.local", "Alice", "Password123", Role.CUSTOMER);

        AuthResponse res = authService.register(req);

        assertNotNull(res.accessToken());
        assertEquals("Bearer", res.tokenType());
        assertEquals(Role.CUSTOMER, res.account().role());
        verify(accountRepository).save(any(Account.class));
    }

    @Test
    void loginRejectsWrongPassword() {
        var account = new Account(
                UUID.randomUUID(), "alice@lien.local", "Alice",
                passwordEncoder.encode("CorrectPass1"), Role.CUSTOMER);
        when(accountRepository.findByEmail("alice@lien.local")).thenReturn(Optional.of(account));

        var ex = assertThrows(ResponseStatusException.class,
                () -> authService.login(new LoginRequest("alice@lien.local", "WrongPass1")));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }
}