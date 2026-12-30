package com.quizarena.controller;

import com.quizarena.model.*;
import com.quizarena.service.QuestionService;
import com.quizarena.service.QuizService;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class QuizControllerAvailabilityTest {
    @Test
    void detailsUseSameInclusiveOpeningAndExclusiveClosingBoundariesAsAttemptStart() {
        Instant opening = Instant.parse("2026-12-30T12:00:00Z");
        Instant closing = opening.plusSeconds(3600);
        Quiz quiz = new Quiz("Schedule", "Description", "General", Difficulty.EASY, 10,
                opening, closing, new User("admin", "admin@example.com", "Admin", "hash", Role.ADMIN));
        quiz.setStatus(QuizStatus.PUBLISHED);
        QuizService quizzes = mock(QuizService.class);
        QuestionService questions = mock(QuestionService.class);
        when(quizzes.require(1L)).thenReturn(quiz);
        when(questions.forQuiz(1L)).thenReturn(List.of());

        assertEquals(Boolean.TRUE, availableAt(quizzes, questions, opening));
        assertEquals(Boolean.FALSE, availableAt(quizzes, questions, opening.minusSeconds(1)));
        assertEquals(Boolean.TRUE, availableAt(quizzes, questions, opening.plusSeconds(1)));
        assertEquals(Boolean.FALSE, availableAt(quizzes, questions, closing));
        assertEquals(Boolean.FALSE, availableAt(quizzes, questions, closing.plusSeconds(1)));
    }

    private Boolean availableAt(QuizService quizzes, QuestionService questions, Instant now) {
        QuizController controller = new QuizController(quizzes, questions, Clock.fixed(now, ZoneOffset.UTC));
        ExtendedModelMap model = new ExtendedModelMap();
        controller.details(1L, model);
        return (Boolean) model.get("available");
    }
}
