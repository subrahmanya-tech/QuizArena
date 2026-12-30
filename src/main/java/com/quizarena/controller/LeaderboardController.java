package com.quizarena.controller;

import com.quizarena.service.LeaderboardService;
import com.quizarena.service.QuizService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/leaderboard")
public class LeaderboardController {
    private final LeaderboardService leaderboard;
    private final QuizService quizzes;

    public LeaderboardController(LeaderboardService leaderboard, QuizService quizzes) {
        this.leaderboard = leaderboard;
        this.quizzes = quizzes;
    }

    @GetMapping("/{quizId}")
    public String show(@PathVariable Long quizId, Model model) {
        model.addAttribute("quiz", quizzes.require(quizId));
        model.addAttribute("entries", leaderboard.forQuiz(quizId));
        return "leaderboard/show";
    }
}
