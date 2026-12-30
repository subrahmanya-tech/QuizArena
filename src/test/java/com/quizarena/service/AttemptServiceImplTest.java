package com.quizarena.service;

import com.quizarena.exception.DomainException;
import com.quizarena.model.*;
import com.quizarena.repository.*;
import com.quizarena.serviceImpl.AttemptServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AttemptServiceImplTest {
    private QuizRepository quizzes;
    private UserRepository users;
    private QuestionRepository questions;
    private AnswerOptionRepository options;
    private QuizAttemptRepository attempts;
    private UserAnswerRepository answers;
    private AttemptServiceImpl service;
    private Clock clock;

    @BeforeEach
    void setUp() {
        quizzes = mock(QuizRepository.class);
        users = mock(UserRepository.class);
        questions = mock(QuestionRepository.class);
        options = mock(AnswerOptionRepository.class);
        attempts = mock(QuizAttemptRepository.class);
        answers = mock(UserAnswerRepository.class);
        clock = Clock.systemUTC();
        service = new AttemptServiceImpl(quizzes, users, questions, options, attempts, answers, clock);
    }

    @Test
    void submissionCalculatesScoreFromStoredCorrectOption() {
        User user = new User("alice", "alice@example.com", "Alice", "hash", Role.USER);
        Quiz quiz = new Quiz("Quiz", "Description", "General", Difficulty.EASY, 10,
                Instant.now().minusSeconds(10), Instant.now().plusSeconds(600),
                new User("admin", "admin@example.com", "Admin", "hash", Role.ADMIN));
        Question question = new Question(quiz, "One?", 5, 1);
        AnswerOption correct = new AnswerOption(question, "Correct", 1, true);
        QuizAttempt attempt = new QuizAttempt(user, quiz, Instant.now().minusSeconds(5),
                Instant.now().plusSeconds(600), 5);
        ReflectionTestUtils.setField(user, "id", 7L);
        ReflectionTestUtils.setField(question, "id", 8L);
        ReflectionTestUtils.setField(attempt, "id", 9L);
        UserAnswer answer = new UserAnswer(attempt, question, correct, Instant.now());

        when(attempts.findByIdForUpdate(9L)).thenReturn(Optional.of(attempt));
        when(questions.findByQuizIdOrderByPositionAsc(null)).thenReturn(List.of(question));
        when(answers.findByAttemptIdAndQuestionId(9L, 8L)).thenReturn(Optional.of(answer));

        QuizAttempt submitted = service.submit(9L, 7L);

        assertEquals(AttemptStatus.SUBMITTED, submitted.getStatus());
        assertEquals(5, submitted.getScore());
        assertEquals(1, submitted.getCorrectCount());
        assertEquals(0, submitted.getIncorrectCount());
        assertEquals(0, submitted.getUnansweredCount());
    }

    @Test
    void attemptCannotBeReadByAnotherUser() {
        User owner = new User("alice", "alice@example.com", "Alice", "hash", Role.USER);
        Quiz quiz = new Quiz("Quiz", "Description", "General", Difficulty.EASY, 10,
                Instant.now(), Instant.now().plusSeconds(600),
                new User("admin", "admin@example.com", "Admin", "hash", Role.ADMIN));
        QuizAttempt attempt = new QuizAttempt(owner, quiz, Instant.now(), Instant.now().plusSeconds(600), 5);
        ReflectionTestUtils.setField(owner, "id", 7L);
        when(attempts.findByIdForUpdate(9L)).thenReturn(Optional.of(attempt));

        assertThrows(AccessDeniedException.class, () -> service.open(9L, 99L));
    }

    @Test
    void startingAttemptUsesLockedQuizAndRejectsDuplicates() {
        User user = new User("alice", "alice@example.com", "Alice", "hash", Role.USER);
        User admin = new User("admin", "admin@example.com", "Admin", "hash", Role.ADMIN);
        Quiz quiz = new Quiz("Quiz", "Description", "General", Difficulty.EASY, 10,
                Instant.now().minusSeconds(10), Instant.now().plusSeconds(600), admin);
        quiz.setStatus(QuizStatus.PUBLISHED);
        Question question = new Question(quiz, "One?", 5, 1);
        ReflectionTestUtils.setField(user, "id", 7L);
        when(quizzes.findByIdForUpdate(2L)).thenReturn(Optional.of(quiz));
        when(users.findById(7L)).thenReturn(Optional.of(user));
        when(attempts.existsByUserIdAndQuizId(7L, 2L)).thenReturn(false);
        when(questions.findByQuizIdOrderByPositionAsc(2L)).thenReturn(List.of(question));
        when(attempts.save(any(QuizAttempt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        QuizAttempt started = service.start(2L, 7L);

        assertEquals(AttemptStatus.ACTIVE, started.getStatus());
        assertEquals(5, started.getMaxScore());
        verify(quizzes).findByIdForUpdate(2L);
        when(attempts.existsByUserIdAndQuizId(7L, 2L)).thenReturn(true);
        assertThrows(DomainException.class, () -> service.start(2L, 7L));
    }

    @Test
    void startingAtOpeningTimeIsAllowed() {
        Instant opening = Instant.parse("2026-12-30T12:00:00Z");

        assertNotNull(startAttemptAt(opening, opening, opening.plusSeconds(3600)));
        verify(attempts).save(any(QuizAttempt.class));
    }

    @Test
    void startingBeforeOpeningTimeIsRejected() {
        Instant opening = Instant.parse("2026-12-30T12:00:00Z");

        assertThrows(DomainException.class,
                () -> startAttemptAt(opening.minusSeconds(1), opening, opening.plusSeconds(3600)));
        verify(attempts, never()).save(any(QuizAttempt.class));
    }

    @Test
    void startingDuringAvailabilityWindowIsAllowed() {
        Instant opening = Instant.parse("2026-12-30T12:00:00Z");
        Instant closing = opening.plusSeconds(3600);

        assertNotNull(startAttemptAt(opening.plusSeconds(1800), opening, closing));
        verify(attempts).save(any(QuizAttempt.class));
    }

    @Test
    void startingAtExclusiveClosingTimeIsRejected() {
        Instant opening = Instant.parse("2026-12-30T12:00:00Z");
        Instant closing = opening.plusSeconds(3600);

        assertThrows(DomainException.class, () -> startAttemptAt(closing, opening, closing));
        verify(attempts, never()).save(any(QuizAttempt.class));
    }

    @Test
    void startingAfterClosingTimeIsRejected() {
        Instant opening = Instant.parse("2026-12-30T12:00:00Z");
        Instant closing = opening.plusSeconds(3600);

        assertThrows(DomainException.class,
                () -> startAttemptAt(closing.plusSeconds(1), opening, closing));
        verify(attempts, never()).save(any(QuizAttempt.class));
    }

    @Test
    void disabledUserCannotStartAttempt() {
        User user = new User("alice", "alice@example.com", "Alice", "hash", Role.USER);
        user.setEnabled(false);
        User admin = new User("admin", "admin@example.com", "Admin", "hash", Role.ADMIN);
        Quiz quiz = new Quiz("Quiz", "Description", "General", Difficulty.EASY, 10,
                Instant.now().minusSeconds(10), Instant.now().plusSeconds(600), admin);
        quiz.setStatus(QuizStatus.PUBLISHED);
        when(quizzes.findByIdForUpdate(2L)).thenReturn(Optional.of(quiz));
        when(users.findById(7L)).thenReturn(Optional.of(user));

        assertThrows(DomainException.class, () -> service.start(2L, 7L));

        verify(attempts, never()).save(any());
    }

    @Test
    void answerAfterDeadlineFinalizesAttemptWithoutSavingTheLateAnswer() {
        User user = new User("alice", "alice@example.com", "Alice", "hash", Role.USER);
        User admin = new User("admin", "admin@example.com", "Admin", "hash", Role.ADMIN);
        Quiz quiz = new Quiz("Quiz", "Description", "General", Difficulty.EASY, 10,
                Instant.now().minusSeconds(60), Instant.now().plusSeconds(600), admin);
        Question question = new Question(quiz, "One?", 5, 1);
        QuizAttempt attempt = new QuizAttempt(user, quiz, Instant.now().minusSeconds(30),
                Instant.now().minusSeconds(1), 5);
        ReflectionTestUtils.setField(user, "id", 7L);
        ReflectionTestUtils.setField(question, "id", 8L);
        ReflectionTestUtils.setField(attempt, "id", 9L);
        when(attempts.findByIdForUpdate(9L)).thenReturn(Optional.of(attempt));
        when(questions.findByQuizIdOrderByPositionAsc(null)).thenReturn(List.of(question));
        when(answers.findByAttemptIdAndQuestionId(9L, 8L)).thenReturn(Optional.empty());

        assertFalse(service.saveAnswer(9L, 7L, 8L, 22L));

        assertEquals(AttemptStatus.EXPIRED, attempt.getStatus());
        assertEquals(0, attempt.getScore());
        verify(options, never()).findById(any());
    }

    @Test
    void repeatedSubmissionDoesNotRecalculateOrChangeACompletedAttempt() {
        User user = new User("alice", "alice@example.com", "Alice", "hash", Role.USER);
        Quiz quiz = new Quiz("Quiz", "Description", "General", Difficulty.EASY, 10,
                Instant.now().minusSeconds(60), Instant.now().plusSeconds(600),
                new User("admin", "admin@example.com", "Admin", "hash", Role.ADMIN));
        QuizAttempt attempt = new QuizAttempt(user, quiz, Instant.now().minusSeconds(30),
                Instant.now().plusSeconds(300), 5);
        ReflectionTestUtils.setField(user, "id", 7L);
        ReflectionTestUtils.setField(attempt, "id", 9L);
        attempt.finish(AttemptStatus.SUBMITTED, Instant.now(), 3, 1, 0, 0, 20);
        when(attempts.findByIdForUpdate(9L)).thenReturn(Optional.of(attempt));

        QuizAttempt repeated = service.submit(9L, 7L);

        assertSame(attempt, repeated);
        assertEquals(3, repeated.getScore());
        verifyNoInteractions(answers);
    }

    private QuizAttempt startAttemptAt(Instant now, Instant startsAt, Instant endsAt) {
        service = new AttemptServiceImpl(quizzes, users, questions, options, attempts, answers,
                Clock.fixed(now, ZoneOffset.UTC));
        User user = new User("alice", "alice@example.com", "Alice", "hash", Role.USER);
        User admin = new User("admin", "admin@example.com", "Admin", "hash", Role.ADMIN);
        Quiz quiz = new Quiz("Quiz", "Description", "General", Difficulty.EASY, 10,
                startsAt, endsAt, admin);
        quiz.setStatus(QuizStatus.PUBLISHED);
        ReflectionTestUtils.setField(user, "id", 7L);
        when(quizzes.findByIdForUpdate(2L)).thenReturn(Optional.of(quiz));
        when(users.findById(7L)).thenReturn(Optional.of(user));
        when(attempts.existsByUserIdAndQuizId(7L, 2L)).thenReturn(false);
        when(questions.findByQuizIdOrderByPositionAsc(2L))
                .thenReturn(List.of(new Question(quiz, "One?", 5, 1)));
        when(attempts.save(any(QuizAttempt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        return service.start(2L, 7L);
    }
}
