package com.lien.identity.service;

import com.lien.identity.api.AuthDtos.*;
import com.lien.identity.domain.Account;
import com.lien.identity.domain.AccountStatus;
import com.lien.identity.domain.Role;
import com.lien.identity.repository.AccountRepository;
import com.lien.identity.security.JwtService;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            AccountRepository accountRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (req.role() == Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Self-registration as ADMIN is not allowed");
        }

        String normalizedEmail = req.email().trim().toLowerCase();
        if (accountRepository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
        }

        Account account = new Account(
                UUID.randomUUID(),
                normalizedEmail,
                req.fullName(),
                passwordEncoder.encode(req.password()),
                req.role()
        );
        accountRepository.save(account);

        return buildAuthResponse(account);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        String normalizedEmail = req.email().trim().toLowerCase();
        Account account = accountRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (!passwordEncoder.matches(req.password(), account.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account is suspended");
        }

        return buildAuthResponse(account);
    }

    @Transactional(readOnly = true)
    public AccountResponse getById(UUID accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
        return AccountResponse.from(account);
    }

    private AuthResponse buildAuthResponse(Account account) {
        String token = jwtService.generateToken(account);
        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                AccountResponse.from(account)
        );
    }
}