package com.quizarena.controller;

import com.quizarena.config.SecurityConfig;
import com.quizarena.model.Difficulty;
import com.quizarena.model.Quiz;
import com.quizarena.model.QuizStatus;
import com.quizarena.model.Role;
import com.quizarena.model.User;
import com.quizarena.security.ArenaUserDetailsService;
import com.quizarena.service.QuestionService;
import com.quizarena.service.QuizService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(QuizController.class)
@Import(SecurityConfig.class)
class QuizAvailabilityTemplateTest {
    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private QuizService quizzes;

    @MockitoBean
    private QuestionService questions;

    @MockitoBean
    private ArenaUserDetailsService userDetailsService;

    @MockitoBean
    private Clock clock;

    private Quiz quiz;

    @BeforeEach
    void setUp() {
        Instant opening = Instant.parse("2025-12-31T18:45:00Z");
        quiz = new Quiz("IST schedule", "Timezone test", "Testing", Difficulty.EASY, 10,
                opening, opening.plusSeconds(3600),
                new User("admin", "admin@example.com", "Admin", "hash", Role.ADMIN));
        quiz.setStatus(QuizStatus.PUBLISHED);
        when(clock.instant()).thenReturn(opening);
        when(quizzes.require(1L)).thenReturn(quiz);
        when(quizzes.published(null, null, null)).thenReturn(List.of(quiz));
        when(questions.forQuiz(1L)).thenReturn(List.of());
    }

    @Test
    void detailsRenderAvailabilityInIstAndEnableStartingAtOpeningInstant() throws Exception {
        mvc.perform(get("/quizzes/1").with(user("participant").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("quiz/details"))
                .andExpect(content().string(containsString(
                        "Available 2026-01-01T00:15 – 2026-01-01T01:15 IST")))
                .andExpect(content().string(containsString(">Start quiz</button>")));
    }

    @Test
    void exploreRendersQuizStartTimeInIst() throws Exception {
        mvc.perform(get("/quizzes").with(user("participant").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("quiz/explore"))
                .andExpect(content().string(containsString("Starts 2026-01-01T00:15 IST")));
    }
}
