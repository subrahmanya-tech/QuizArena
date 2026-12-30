package com.quizarena.security;

import com.quizarena.model.User;
import com.quizarena.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class ArenaUserDetailsService implements UserDetailsService {
    private final UserRepository users;

    public ArenaUserDetailsService(UserRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String identity) throws UsernameNotFoundException {
        User user = users.findByUsernameIgnoreCaseOrEmailIgnoreCase(identity, identity)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid username/email or password."));
        return new ArenaUserDetails(user);
    }
}
