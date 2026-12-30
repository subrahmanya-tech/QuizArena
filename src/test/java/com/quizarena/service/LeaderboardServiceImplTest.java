package com.quizarena.service;

import com.quizarena.model.*;
import com.quizarena.repository.QuizAttemptRepository;
import com.quizarena.repository.QuizRepository;
import com.quizarena.serviceImpl.LeaderboardServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class LeaderboardServiceImplTest {
    @Test
    void exactScoreAndTimeTiesShareRank() {
        QuizRepository quizzes = mock(QuizRepository.class);
        QuizAttemptRepository attempts = mock(QuizAttemptRepository.class);
        User admin = new User("admin", "admin@example.com", "Admin", "hash", Role.ADMIN);
        Quiz quiz = new Quiz("Quiz", "Description", "General", Difficulty.EASY, 10,
                Instant.now(), Instant.now().plusSeconds(600), admin);
        ReflectionTestUtils.setField(quiz, "id", 1L);
        when(quizzes.findById(1L)).thenReturn(Optional.of(quiz));
        QuizAttempt first = completedAttempt(quiz, "A", 11L, 8, 30);
        QuizAttempt tied = completedAttempt(quiz, "B", 12L, 8, 30);
        QuizAttempt third = completedAttempt(quiz, "C", 13L, 7, 45);
        when(attempts.findByQuizIdAndStatusInOrderByScoreDescCompletionSecondsAsc(
                eq(1L), anyList())).thenReturn(List.of(first, tied, third));

        var result = new LeaderboardServiceImpl(quizzes, attempts).forQuiz(1L);

        assertEquals(List.of(1, 1, 3), result.stream().map(LeaderboardService.LeaderboardEntry::rank).toList());
    }

    private QuizAttempt completedAttempt(Quiz quiz, String username, long id, int score, long seconds) {
        User user = new User(username, username.toLowerCase() + "@example.com", username, "hash", Role.USER);
        QuizAttempt attempt = new QuizAttempt(user, quiz, Instant.now().minusSeconds(60),
                Instant.now().plusSeconds(600), 10);
        ReflectionTestUtils.setField(attempt, "id", id);
        attempt.finish(AttemptStatus.SUBMITTED, Instant.now(), score, 1, 0, 0, seconds);
        return attempt;
    }
}
