package com.quizarena.controller;

import com.quizarena.exception.DomainException;
import com.quizarena.model.AttemptStatus;
import com.quizarena.security.ArenaUserDetails;
import com.quizarena.service.AttemptService;
import com.quizarena.service.QuizService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@Controller
@RequestMapping("/attempts")
public class AttemptController {
    private final AttemptService attempts;
    private final QuizService quizzes;

    public AttemptController(AttemptService attempts, QuizService quizzes) {
        this.attempts = attempts;
        this.quizzes = quizzes;
    }

    @PostMapping("/start/{quizId}")
    public String start(@PathVariable Long quizId, @AuthenticationPrincipal ArenaUserDetails user,
                        RedirectAttributes redirect) {
        try {
            var attempt = attempts.start(quizId, user.getId());
            return "redirect:/attempts/" + attempt.getId();
        } catch (DomainException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
            return "redirect:/quizzes/" + quizId;
        }
    }

    @GetMapping("/{id}")
    public String active(@PathVariable Long id, @AuthenticationPrincipal ArenaUserDetails user, Model model) {
        var attempt = attempts.open(id, user.getId());
        if (attempt.getStatus() != AttemptStatus.ACTIVE) return "redirect:/attempts/" + id + "/result";
        model.addAttribute("attempt", attempt);
        model.addAttribute("questions", attempts.questionsFor(attempt));
        model.addAttribute("quiz", quizzes.require(attempt.getQuiz().getId()));
        return "attempt/active";
    }

    @PostMapping("/{id}/answers")
    public ResponseEntity<Void> answer(@PathVariable Long id, @RequestParam Long questionId,
                         @RequestParam(required = false) Long optionId,
                         @AuthenticationPrincipal ArenaUserDetails user) {
        try {
            if (!attempts.saveAnswer(id, user.getId(), questionId, optionId)) {
                return ResponseEntity.status(HttpStatus.CONFLICT).build();
            }
            return ResponseEntity.noContent().build();
        } catch (DomainException exception) {
            return ResponseEntity.badRequest().build();
        }
    }

    @PostMapping("/{id}/submit")
    public String submit(@PathVariable Long id, @AuthenticationPrincipal ArenaUserDetails user) {
        attempts.submit(id, user.getId());
        return "redirect:/attempts/" + id + "/result";
    }

    @GetMapping("/{id}/result")
    public String result(@PathVariable Long id, @AuthenticationPrincipal ArenaUserDetails user, Model model) {
        var attempt = attempts.result(id, user.getId());
        model.addAttribute("result", attempts.resultView(attempt));
        model.addAttribute("isAdmin", false);
        return "result/detail";
    }
}
