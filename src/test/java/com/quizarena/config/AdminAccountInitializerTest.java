package com.quizarena.config;

import com.quizarena.model.Role;
import com.quizarena.model.User;
import com.quizarena.repository.UserRepository;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AdminAccountInitializerTest {
    private UserRepository users;
    private BCryptPasswordEncoder encoder;
    private ValidatorFactory validatorFactory;
    private Validator validator;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        encoder = new BCryptPasswordEncoder();
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterEach
    void closeValidatorFactory() {
        validatorFactory.close();
    }

    @Test
    void provisionsValidAdminWithBcryptAndLeavesExistingAdminUntouched() {
        AdminAccountInitializer initializer = initializer("arena-admin", "admin@example.com", "strong-admin-secret");
        when(users.findByUsernameIgnoreCase("arena-admin")).thenReturn(Optional.empty());
        when(users.existsByEmailIgnoreCase("admin@example.com")).thenReturn(false);
        when(users.existsByUsernameIgnoreCase("admin@example.com")).thenReturn(false);
        when(users.existsByEmailIgnoreCase("arena-admin")).thenReturn(false);
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        initializer.run(null);

        var saved = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertEquals(Role.ADMIN, saved.getValue().getRole());
        assertTrue(encoder.matches("strong-admin-secret", saved.getValue().getPasswordHash()));

        User existing = new User("arena-admin", "existing@example.com", "Existing Admin", "unchanged", Role.ADMIN);
        when(users.findByUsernameIgnoreCase("arena-admin")).thenReturn(Optional.of(existing));
        initializer.run(null);
        verify(users, times(1)).save(any(User.class));
        assertEquals("existing@example.com", existing.getEmail());
        assertEquals("unchanged", existing.getPasswordHash());
    }

    @Test
    void rejectsInvalidAdminUsernameOrEmailWithoutDatabaseChanges() {
        AdminAccountInitializer invalidUsername =
                initializer("not a valid username", "admin@example.com", "strong-admin-secret");
        assertThrows(IllegalStateException.class, () -> invalidUsername.run(null));

        AdminAccountInitializer invalidEmail =
                initializer("arena-admin", "not-an-email", "strong-admin-secret");
        assertThrows(IllegalStateException.class, () -> invalidEmail.run(null));

        verifyNoInteractions(users);
    }

    @Test
    void rejectsAdminPasswordsBelowMinimumOrAboveBcryptByteLimit() {
        assertThrows(IllegalStateException.class,
                () -> initializer("arena-admin", "admin@example.com", "short-pass").run(null));
        assertThrows(IllegalStateException.class,
                () -> initializer("arena-admin", "admin@example.com", "é".repeat(37)).run(null));
        verifyNoInteractions(users);
    }

    @Test
    void doesNothingWhenAllAdminSettingsAreBlank() {
        initializer("", "", "").run(null);
        verifyNoInteractions(users);
    }

    private AdminAccountInitializer initializer(String username, String email, String password) {
        return new AdminAccountInitializer(users, encoder, validator, username, email, password);
    }
}
