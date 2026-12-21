package com.lien.identity.config;

import com.lien.identity.domain.Account;
import com.lien.identity.domain.Role;
import com.lien.identity.repository.AccountRepository;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class BootstrapAdminRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminRunner.class);

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean enabled;
    private final String email;
    private final String password;
    private final String fullName;

    public BootstrapAdminRunner(
            AccountRepository accountRepository,
            PasswordEncoder passwordEncoder,
            @Value("${lien.bootstrap-admin.enabled:false}") boolean enabled,
            @Value("${lien.bootstrap-admin.email}") String email,
            @Value("${lien.bootstrap-admin.password}") String password,
            @Value("${lien.bootstrap-admin.full-name}") String fullName) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.enabled = enabled;
        this.email = email.trim().toLowerCase();
        this.password = password;
        this.fullName = fullName;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }
        if (accountRepository.existsByEmail(email)) {
            return;
        }
        Account admin = new Account(
                UUID.randomUUID(),
                email,
                fullName,
                passwordEncoder.encode(password),
                Role.ADMIN
        );
        accountRepository.save(admin);
        log.info("Seeded bootstrap ADMIN account: {}", email);
    }
}