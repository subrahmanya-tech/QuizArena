package com.quizarena.controller;

import com.quizarena.dto.RegistrationRequest;
import com.quizarena.exception.DomainException;
import com.quizarena.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/auth")
public class AuthController {
    private final UserService users;

    public AuthController(UserService users) {
        this.users = users;
    }

    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("registration", new RegistrationRequest());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registration") RegistrationRequest registration,
                           BindingResult result,
                           Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) return "auth/register";
        try {
            users.register(registration);
        } catch (DomainException exception) {
            model.addAttribute("formError", exception.getMessage());
            return "auth/register";
        }
        redirect.addFlashAttribute("registered", true);
        return "redirect:/auth/login";
    }
}
