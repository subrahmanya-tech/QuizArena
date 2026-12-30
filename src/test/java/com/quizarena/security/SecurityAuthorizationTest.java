package com.quizarena.security;

import com.quizarena.config.SecurityConfig;
import com.quizarena.controller.HomeController;
import com.quizarena.model.Role;
import com.quizarena.model.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(HomeController.class)
@Import(SecurityConfig.class)
class SecurityAuthorizationTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private ArenaUserDetailsService userDetailsService;

    @Test
    void userCannotAccessAdminRoutes() throws Exception {
        mvc.perform(get("/admin/dashboard").with(user("member").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCannotStartUserOnlyAttempts() throws Exception {
        mvc.perform(post("/attempts/start/1").with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousAdminRequestRedirectsToLogin() throws Exception {
        mvc.perform(get("/admin/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/auth/login"));
    }

    @Test
    void logoutRequiresCsrfToken() throws Exception {
        mvc.perform(post("/auth/logout").with(user("member").roles("USER")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/auth/logout").with(user("member").roles("USER")).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login?logout"));
    }

    @Test
    void usernameLoginUsesConfiguredUserDetailsServiceAndBcryptEncoder() throws Exception {
        User account = account("alice", "alice@example.com", true);
        org.mockito.Mockito.when(userDetailsService.loadUserByUsername("alice"))
                .thenReturn(new ArenaUserDetails(account));

        mvc.perform(post("/auth/login").with(csrf())
                        .param("identity", "alice")
                        .param("password", "test-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/dashboard"));
    }

    @Test
    void emailLoginUsesConfiguredUserDetailsService() throws Exception {
        User account = account("alice", "alice@example.com", true);
        org.mockito.Mockito.when(userDetailsService.loadUserByUsername("alice@example.com"))
                .thenReturn(new ArenaUserDetails(account));

        mvc.perform(post("/auth/login").with(csrf())
                        .param("identity", "alice@example.com")
                        .param("password", "test-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/dashboard"));
    }

    @Test
    void incorrectPasswordAndDisabledAccountCannotAuthenticate() throws Exception {
        User account = account("alice", "alice@example.com", true);
        org.mockito.Mockito.when(userDetailsService.loadUserByUsername("alice"))
                .thenReturn(new ArenaUserDetails(account));
        mvc.perform(post("/auth/login").with(csrf())
                        .param("identity", "alice")
                        .param("password", "incorrect-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login?error"));

        account.setEnabled(false);
        org.mockito.Mockito.when(userDetailsService.loadUserByUsername("alice"))
                .thenReturn(new ArenaUserDetails(account));
        mvc.perform(post("/auth/login").with(csrf())
                        .param("identity", "alice")
                        .param("password", "test-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login?error"));
    }

    private User account(String username, String email, boolean enabled) {
        User account = new User(username, email, username, passwordEncoder.encode("test-password"), Role.USER);
        account.setEnabled(enabled);
        return account;
    }
}
