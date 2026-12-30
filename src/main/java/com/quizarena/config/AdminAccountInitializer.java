package com.quizarena.config;

import com.quizarena.model.Role;
import com.quizarena.model.User;
import com.quizarena.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
public class AdminAccountInitializer implements ApplicationRunner {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Validator validator;
    private final String username;
    private final String email;
    private final String password;

    public AdminAccountInitializer(UserRepository users, PasswordEncoder passwordEncoder, Validator validator,
                                   @Value("${quizarena.admin.username:}") String username,
                                   @Value("${quizarena.admin.email:}") String email,
                                   @Value("${quizarena.admin.password:}") String password) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.validator = validator;
        this.username = username;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String normalizedUsername = username.trim();
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        boolean any = !normalizedUsername.isBlank() || !normalizedEmail.isBlank() || !password.isBlank();
        if (!any) return;
        if (normalizedUsername.isBlank() || normalizedEmail.isBlank() || password.isBlank()) {
            throw new IllegalStateException("Set ADMIN_USERNAME, ADMIN_EMAIL, and ADMIN_PASSWORD together.");
        }
        if (!validator.validate(new AdminIdentity(normalizedUsername, normalizedEmail)).isEmpty()) {
            throw new IllegalStateException("ADMIN_USERNAME or ADMIN_EMAIL is invalid.");
        }
        if (password.codePointCount(0, password.length()) < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("ADMIN_PASSWORD must contain at least 12 characters and fit BCrypt's input limit.");
        }
        User existing = users.findByUsernameIgnoreCase(normalizedUsername).orElse(null);
        if (existing != null) {
            if (existing.getRole() != Role.ADMIN) {
                throw new IllegalStateException("Configured administrator username belongs to a non-admin account.");
            }
            return;
        }
        if (users.existsByEmailIgnoreCase(normalizedEmail) || users.existsByUsernameIgnoreCase(normalizedEmail)
                || users.existsByEmailIgnoreCase(normalizedUsername)) {
            throw new IllegalStateException("Configured administrator email is already in use.");
        }
        users.save(new User(normalizedUsername, normalizedEmail, normalizedUsername,
                passwordEncoder.encode(password), Role.ADMIN));
    }

    private record AdminIdentity(
            @NotBlank @Size(min = 3, max = 64) @Pattern(regexp = "\\S+") String username,
            @NotBlank @Email @Size(max = 254) String email) {
    }
}
