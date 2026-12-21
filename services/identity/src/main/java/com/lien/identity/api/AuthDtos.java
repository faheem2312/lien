package com.lien.identity.api;

import com.lien.identity.domain.Account;
import com.lien.identity.domain.AccountStatus;
import com.lien.identity.domain.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 2, max = 150) String fullName,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotNull Role role
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record AccountResponse(
            UUID id,
            String email,
            String fullName,
            Role role,
            AccountStatus status,
            Instant createdAt
    ) {
        public static AccountResponse from(Account account) {
            return new AccountResponse(
                    account.getId(),
                    account.getEmail(),
                    account.getFullName(),
                    account.getRole(),
                    account.getStatus(),
                    account.getCreatedAt()
            );
        }
    }

    public record AuthResponse(
            String accessToken,
            String tokenType,
            long expiresInSeconds,
            AccountResponse account
    ) {}

    public record ApiError(
            String code,
            String message,
            String requestId
    ) {}
}