package com.quizarena.service;

import com.quizarena.exception.DomainException;
import com.quizarena.model.*;
import com.quizarena.repository.AnswerOptionRepository;
import com.quizarena.repository.QuestionRepository;
import com.quizarena.repository.QuizAttemptRepository;
import com.quizarena.repository.QuizRepository;
import com.quizarena.serviceImpl.QuizServiceImpl;
import com.quizarena.service.AttemptService;
import com.quizarena.dto.QuizForm;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class QuizServiceImplTest {
    private QuizRepository quizzes;
    private QuestionRepository questions;
    private AnswerOptionRepository options;
    private QuizAttemptRepository attempts;
    private AttemptService attemptService;
    private QuizServiceImpl service;
    private Quiz quiz;
    private Question question;

    @BeforeEach
    void setUp() {
        quizzes = mock(QuizRepository.class);
        questions = mock(QuestionRepository.class);
        options = mock(AnswerOptionRepository.class);
        attempts = mock(QuizAttemptRepository.class);
        attemptService = mock(AttemptService.class);
        service = new QuizServiceImpl(quizzes, questions, options, attempts, attemptService);
        User admin = new User("admin", "admin@example.com", "Admin", "hash", Role.ADMIN);
        quiz = new Quiz("Challenge", "Description", "General", Difficulty.EASY, 10,
                Instant.now(), Instant.now().plusSeconds(3600), admin);
        question = new Question(quiz, "Question?", 5, 1);
        when(quizzes.findById(1L)).thenReturn(java.util.Optional.of(quiz));
        when(quizzes.findByIdForUpdate(1L)).thenReturn(java.util.Optional.of(quiz));
    }

    @Test
    void publishRequiresExactlyFourOptionsAndOneCorrectAnswer() {
        when(questions.findByQuizIdOrderByPositionAsc(1L)).thenReturn(List.of(question));
        when(options.countByQuestionId(question.getId())).thenReturn(3L);
        assertThrows(DomainException.class, () -> service.publish(1L));
        verify(questions).findByQuizIdOrderByPositionAsc(1L);
    }

    @Test
    void publishChangesStatusWhenQuestionRulesPass() {
        when(questions.findByQuizIdOrderByPositionAsc(1L)).thenReturn(List.of(question));
        when(options.countByQuestionId(question.getId())).thenReturn(4L);
        when(options.countByQuestionIdAndCorrectTrue(question.getId())).thenReturn(1L);

        service.publish(1L);

        assertEquals(QuizStatus.PUBLISHED, quiz.getStatus());
    }

    @Test
    void deleteRefusesQuizWithAttempts() {
        when(attempts.countByQuizId(1L)).thenReturn(1L);
        assertThrows(DomainException.class, () -> service.delete(1L));
        verify(quizzes, never()).delete(any(Quiz.class));
    }

    @Test
    void onlyDraftQuizCanBePublishedAndOnlyPublishedQuizCanBeClosed() {
        quiz.setStatus(QuizStatus.CLOSED);
        assertThrows(DomainException.class, () -> service.publish(1L));
        assertThrows(DomainException.class, () -> service.close(1L));
        quiz.setStatus(QuizStatus.DRAFT);
        assertThrows(DomainException.class, () -> service.unpublish(1L));
    }

    @Test
    void closingPublishedQuizFinalizesItsActiveAttempts() {
        quiz.setStatus(QuizStatus.PUBLISHED);
        when(quizzes.findByIdForUpdate(1L)).thenReturn(java.util.Optional.of(quiz));
        when(attempts.findIdsByQuizIdAndStatus(1L, AttemptStatus.ACTIVE)).thenReturn(List.of(5L, 6L));

        service.close(1L);

        assertEquals(QuizStatus.CLOSED, quiz.getStatus());
        verify(attemptService).expireForQuizClosure(5L);
        verify(attemptService).expireForQuizClosure(6L);
    }

    @Test
    void createConvertsAdminIstTimesToUtcInstantsAcrossDateRollover() {
        QuizForm form = new QuizForm();
        form.setTitle("IST schedule");
        form.setDescription("Timezone conversion test");
        form.setCategory("Testing");
        form.setDifficulty(Difficulty.EASY);
        form.setDurationMinutes(10);
        form.setStartsAt(LocalDateTime.parse("2026-01-01T00:15:00"));
        form.setEndsAt(LocalDateTime.parse("2026-01-01T01:15:00"));
        when(quizzes.save(any(Quiz.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Quiz created = service.create(form,
                new User("admin", "admin@example.com", "Admin", "hash", Role.ADMIN));

        assertEquals(Instant.parse("2025-12-31T18:45:00Z"), created.getStartsAt());
        assertEquals(Instant.parse("2025-12-31T19:45:00Z"), created.getEndsAt());
    }

    @Test
    void updateConvertsEditedIstTimesToUtcInstants() {
        QuizForm form = new QuizForm();
        form.setTitle("Edited schedule");
        form.setDescription("Timezone conversion test");
        form.setCategory("Testing");
        form.setDifficulty(Difficulty.MEDIUM);
        form.setDurationMinutes(20);
        form.setStartsAt(LocalDateTime.parse("2026-01-02T09:00:00"));
        form.setEndsAt(LocalDateTime.parse("2026-01-02T10:00:00"));
        when(attempts.countByQuizId(1L)).thenReturn(0L);

        Quiz updated = service.update(1L, form);

        assertEquals(Instant.parse("2026-01-02T03:30:00Z"), updated.getStartsAt());
        assertEquals(Instant.parse("2026-01-02T04:30:00Z"), updated.getEndsAt());
    }
}
