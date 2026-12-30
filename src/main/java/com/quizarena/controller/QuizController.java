package com.quizarena.controller;

import com.quizarena.model.Quiz;
import com.quizarena.service.QuestionService;
import com.quizarena.service.QuizService;
import com.quizarena.model.Difficulty;
import com.quizarena.time.QuizAvailability;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/quizzes")
public class QuizController {
    private final QuizService quizzes;
    private final QuestionService questions;
    private final Clock clock;

    public QuizController(QuizService quizzes, QuestionService questions, Clock clock) {
        this.quizzes = quizzes;
        this.questions = questions;
        this.clock = clock;
    }

    @GetMapping
    public String explore(@RequestParam(required = false) String search,
                          @RequestParam(required = false) String category,
                          @RequestParam(required = false) Difficulty difficulty, Model model) {
        model.addAttribute("quizzes", quizzes.published(search, category, difficulty));
        model.addAttribute("search", search == null ? "" : search);
        model.addAttribute("category", category == null ? "" : category);
        model.addAttribute("difficulty", difficulty);
        model.addAttribute("difficulties", Difficulty.values());
        model.addAttribute("now", clock.instant());
        return "quiz/explore";
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Model model) {
        Quiz quiz = quizzes.require(id);
        if (quiz.getStatus() != com.quizarena.model.QuizStatus.PUBLISHED) {
            throw new com.quizarena.exception.DomainException("Quiz was not found.");
        }
        model.addAttribute("quiz", quiz);
        var quizQuestions = questions.forQuiz(id);
        model.addAttribute("questions", quizQuestions);
        model.addAttribute("questionCount", quizQuestions.size());
        Instant now = clock.instant();
        model.addAttribute("now", now);
        model.addAttribute("available", QuizAvailability.isAvailableAt(
                quiz.getStartsAt(), quiz.getEndsAt(), now));
        return "quiz/details";
    }
}
