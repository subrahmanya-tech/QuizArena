package com.quizarena.controller;

import com.quizarena.model.*;
import com.quizarena.repository.*;
import com.quizarena.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;

import java.time.Instant;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminControllerTimezoneTest {
    @Test
    void editFormShowsSavedInstantsInAsiaKolkataLocalTime() {
        QuizService quizzes = mock(QuizService.class);
        Quiz quiz = new Quiz("Schedule", "Description", "General", Difficulty.EASY, 10,
                Instant.parse("2025-12-31T18:45:00Z"), Instant.parse("2025-12-31T19:45:00Z"),
                new User("admin", "admin@example.com", "Admin", "hash", Role.ADMIN));
        when(quizzes.require(1L)).thenReturn(quiz);

        AdminController controller = new AdminController(quizzes, mock(QuestionService.class),
                mock(UserRepository.class), mock(QuizAttemptRepository.class),
                mock(AnswerOptionRepository.class), mock(AttemptService.class),
                mock(AdminReportService.class), mock(UserService.class));
        ExtendedModelMap model = new ExtendedModelMap();

        String view = controller.editQuiz(1L, model);
        com.quizarena.dto.QuizForm form = (com.quizarena.dto.QuizForm) model.get("form");

        assertEquals("admin/quiz-form", view);
        assertEquals(LocalDateTime.parse("2026-01-01T00:15:00"), form.getStartsAt());
        assertEquals(LocalDateTime.parse("2026-01-01T01:15:00"), form.getEndsAt());
    }
}
