package com.quizarena.service;

import com.quizarena.dto.RegistrationRequest;
import com.quizarena.dto.ProfileUpdateRequest;
import com.quizarena.model.User;

import java.util.List;

public interface UserService {
    User register(RegistrationRequest request);
    User requireByUsername(String username);
    User updateProfile(Long userId, ProfileUpdateRequest request);
    List<User> searchParticipants(String search);
    void setParticipantEnabled(Long userId, boolean enabled);
}
