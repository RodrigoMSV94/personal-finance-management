package com.personalfinancemanagement.application.account;

import com.personalfinancemanagement.application.port.AccountPort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserRegistrationService {
    private final AccountPort accountPort;
    private final PasswordEncoder passwordEncoder;

    public UserRegistrationService(AccountPort accountPort, PasswordEncoder passwordEncoder) {
        this.accountPort = accountPort;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void register(String email, String rawPassword, String displayName) {
        String normalizedEmail = email.trim().toLowerCase();
        if (accountPort.emailExists(normalizedEmail)) {
            throw new IllegalArgumentException("Ya existe una cuenta con ese correo electrónico.");
        }
        accountPort.create(normalizedEmail, passwordEncoder.encode(rawPassword), displayName.trim());
    }
}
