package com.quizarena.serviceImpl;

import com.quizarena.dto.RegistrationRequest;
import com.quizarena.dto.ProfileUpdateRequest;
import com.quizarena.exception.DomainException;
import com.quizarena.model.Role;
import com.quizarena.model.User;
import com.quizarena.repository.UserRepository;
import com.quizarena.service.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.List;

@Service
public class UserServiceImpl implements UserService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public User register(RegistrationRequest request) {
        if (request == null) throw new DomainException("Registration details are required.");
        String username = request.getUsername() == null ? "" : request.getUsername().trim();
        String email = request.getEmail() == null ? "" : request.getEmail().trim().toLowerCase(Locale.ROOT);
        String displayName = request.getDisplayName() == null ? "" : request.getDisplayName().trim();
        if (username.length() < 3 || username.length() > 64 || email.isBlank() || displayName.isBlank()
                || displayName.length() > 100) {
            throw new DomainException("Enter a valid username, email, and display name.");
        }
        if (users.existsByUsernameIgnoreCase(username) || users.existsByEmailIgnoreCase(username)) {
            throw new DomainException("That username is already in use.");
        }
        if (users.existsByEmailIgnoreCase(email) || users.existsByUsernameIgnoreCase(email)) {
            throw new DomainException("That email address is already registered.");
        }
        if (request.getPassword() == null) throw new DomainException("A password is required.");
        if (request.getPassword().length() < 10
                || !request.getPassword().equals(request.getConfirmPassword())) {
            throw new DomainException("Use a password of at least 10 characters and confirm it correctly.");
        }
        if (request.getPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new DomainException("Password is too long for the configured password hasher.");
        }
        User user = new User(username, email,
                displayName, passwordEncoder.encode(request.getPassword()), Role.USER);
        return users.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public User requireByUsername(String username) {
        return users.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new DomainException("User was not found."));
    }

    @Override
    @Transactional
    public User updateProfile(Long userId, ProfileUpdateRequest request) {
        if (request == null || request.getEmail() == null || request.getDisplayName() == null
                || request.getEmail().isBlank() || request.getDisplayName().isBlank()) {
            throw new DomainException("Email and display name are required.");
        }
        User user = users.findById(userId)
                .orElseThrow(() -> new DomainException("User was not found."));
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        String displayName = request.getDisplayName().trim();
        if (users.existsByEmailIgnoreCaseAndIdNot(email, userId)
                || users.existsByUsernameIgnoreCaseAndIdNot(email, userId)) {
            throw new DomainException("That email address is already registered.");
        }
        user.setEmail(email);
        user.setDisplayName(displayName);
        return user;
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> searchParticipants(String search) {
        return users.searchParticipants(Role.USER, search == null ? "" : search.trim());
    }

    @Override
    @Transactional
    public void setParticipantEnabled(Long userId, boolean enabled) {
        User user = users.findById(userId)
                .orElseThrow(() -> new DomainException("Participant was not found."));
        if (user.getRole() != Role.USER) {
            throw new DomainException("Only participant accounts can be managed here.");
        }
        user.setEnabled(enabled);
    }
}
