package com.quizarena.controller;

import com.quizarena.model.AttemptStatus;
import com.quizarena.model.User;
import com.quizarena.dto.ProfileUpdateRequest;
import com.quizarena.exception.DomainException;
import com.quizarena.repository.QuizAttemptRepository;
import com.quizarena.repository.UserRepository;
import com.quizarena.security.ArenaUserDetails;
import com.quizarena.service.QuizService;
import com.quizarena.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/user")
public class UserController {
    private final QuizService quizzes;
    private final QuizAttemptRepository attempts;
    private final UserRepository users;
    private final UserService userService;

    public UserController(QuizService quizzes, QuizAttemptRepository attempts, UserRepository users,
                          UserService userService) {
        this.quizzes = quizzes;
        this.attempts = attempts;
        this.users = users;
        this.userService = userService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal ArenaUserDetails principal, Model model) {
        User user = activeUser(principal.getId());
        model.addAttribute("available", quizzes.published("", "", null));
        model.addAttribute("attempts", attempts.findByUserIdOrderByStartedAtDesc(principal.getId()));
        model.addAttribute("attemptedCount", attempts.countByUserId(principal.getId()));
        model.addAttribute("completedCount", attempts.countByUserIdAndStatus(principal.getId(), AttemptStatus.SUBMITTED)
                + attempts.countByUserIdAndStatus(principal.getId(), AttemptStatus.EXPIRED));
        model.addAttribute("user", user);
        return "user/dashboard";
    }

    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal ArenaUserDetails principal, Model model) {
        User user = activeUser(principal.getId());
        model.addAttribute("user", user);
        model.addAttribute("profile", profileRequest(user));
        return "user/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@AuthenticationPrincipal ArenaUserDetails principal,
                                @Valid @ModelAttribute("profile") ProfileUpdateRequest profile,
                                BindingResult binding, Model model, RedirectAttributes redirect) {
        User user = activeUser(principal.getId());
        if (binding.hasErrors()) {
            model.addAttribute("user", user);
            return "user/profile";
        }
        try {
            userService.updateProfile(principal.getId(), profile);
            redirect.addFlashAttribute("success", "Profile updated.");
            return "redirect:/user/profile";
        } catch (DomainException exception) {
            model.addAttribute("user", user);
            model.addAttribute("formError", exception.getMessage());
            return "user/profile";
        }
    }

    private ProfileUpdateRequest profileRequest(User user) {
        ProfileUpdateRequest request = new ProfileUpdateRequest();
        request.setEmail(user.getEmail());
        request.setDisplayName(user.getDisplayName());
        return request;
    }

    private User activeUser(Long userId) {
        User user = users.findById(userId).orElseThrow();
        if (!user.isEnabled()) throw new AccessDeniedException("This participant account is disabled.");
        return user;
    }
}
