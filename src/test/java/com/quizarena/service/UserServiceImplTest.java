package com.quizarena.service;

import com.quizarena.dto.RegistrationRequest;
import com.quizarena.dto.ProfileUpdateRequest;
import com.quizarena.exception.DomainException;
import com.quizarena.model.Role;
import com.quizarena.model.User;
import com.quizarena.repository.UserRepository;
import com.quizarena.serviceImpl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UserServiceImplTest {
    private UserRepository users;
    private UserServiceImpl service;
    private BCryptPasswordEncoder encoder;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        encoder = new BCryptPasswordEncoder();
        service = new UserServiceImpl(users, encoder);
    }

    @Test
    void registrationAlwaysCreatesUserAndStoresBcryptHash() {
        RegistrationRequest request = new RegistrationRequest();
        request.setUsername("alice");
        request.setEmail("Alice@example.com");
        request.setDisplayName("Alice");
        request.setPassword("a-secure-passphrase");
        request.setConfirmPassword("a-secure-passphrase");
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User saved = service.register(request);

        assertEquals(Role.USER, saved.getRole());
        assertNotEquals(request.getPassword(), saved.getPasswordHash());
        assertTrue(encoder.matches(request.getPassword(), saved.getPasswordHash()));
        assertEquals("alice@example.com", saved.getEmail());
    }

    @Test
    void registrationRejectsDuplicateUsername() {
        RegistrationRequest request = new RegistrationRequest();
        request.setUsername("Alice");
        request.setEmail("alice@example.com");
        when(users.existsByUsernameIgnoreCase("Alice")).thenReturn(true);

        assertThrows(DomainException.class, () -> service.register(request));
        verify(users, never()).save(any());
    }

    @Test
    void registrationRejectsUsernameThatCollidesWithAnotherAccountsEmail() {
        RegistrationRequest request = new RegistrationRequest();
        request.setUsername("alice@example.com");
        request.setEmail("new@example.com");
        request.setDisplayName("Alice");
        request.setPassword("a-secure-passphrase");
        request.setConfirmPassword("a-secure-passphrase");
        when(users.existsByEmailIgnoreCase("alice@example.com")).thenReturn(true);

        assertThrows(DomainException.class, () -> service.register(request));
        verify(users, never()).save(any());
    }

    @Test
    void requireUserLooksUpCaseInsensitively() {
        User user = new User("alice", "alice@example.com", "Alice", "hash", Role.USER);
        when(users.findByUsernameIgnoreCase("alice")).thenReturn(Optional.of(user));
        assertSame(user, service.requireByUsername("alice"));
    }

    @Test
    void updateProfileNormalizesEmailAndRejectsAnotherAccountsEmail() {
        User user = new User("alice", "old@example.com", "Alice", "hash", Role.USER);
        when(users.findById(7L)).thenReturn(Optional.of(user));
        ProfileUpdateRequest request = new ProfileUpdateRequest();
        request.setEmail(" NEW@EXAMPLE.COM ");
        request.setDisplayName(" Alice New ");

        service.updateProfile(7L, request);

        assertEquals("new@example.com", user.getEmail());
        assertEquals("Alice New", user.getDisplayName());
        when(users.existsByEmailIgnoreCaseAndIdNot("taken@example.com", 7L)).thenReturn(true);
        request.setEmail("taken@example.com");
        assertThrows(DomainException.class, () -> service.updateProfile(7L, request));
    }

    @Test
    void participantManagementCannotDisableAnAdministrator() {
        when(users.findById(4L)).thenReturn(Optional.of(
                new User("admin", "admin@example.com", "Admin", "hash", Role.ADMIN)));
        assertThrows(DomainException.class, () -> service.setParticipantEnabled(4L, false));
        verify(users, never()).save(any());
    }
}
