package com.quizarena.service;

import com.quizarena.dto.QuestionForm;
import com.quizarena.exception.DomainException;
import com.quizarena.model.*;
import com.quizarena.repository.AnswerOptionRepository;
import com.quizarena.repository.QuestionRepository;
import com.quizarena.repository.QuizAttemptRepository;
import com.quizarena.serviceImpl.QuestionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class QuestionServiceImplTest {
    private QuizService quizzes;
    private QuestionRepository questions;
    private AnswerOptionRepository options;
    private QuizAttemptRepository attempts;
    private QuestionServiceImpl service;
    private Quiz quiz;

    @BeforeEach
    void setUp() {
        quizzes = mock(QuizService.class);
        questions = mock(QuestionRepository.class);
        options = mock(AnswerOptionRepository.class);
        attempts = mock(QuizAttemptRepository.class);
        service = new QuestionServiceImpl(quizzes, questions, options, attempts);
        quiz = new Quiz("Quiz", "Description", "General", Difficulty.EASY, 10,
                Instant.now(), Instant.now().plusSeconds(600),
                new User("admin", "admin@example.com", "Admin", "hash", Role.ADMIN));
        when(quizzes.require(2L)).thenReturn(quiz);
        when(quizzes.requireForUpdate(2L)).thenReturn(quiz);
        when(questions.save(any(Question.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void addingQuestionPersistsFourOptionsAndOneCorrectAnswer() {
        QuestionForm form = validForm();
        when(questions.existsByQuizIdAndPosition(2L, 1)).thenReturn(false);

        service.add(2L, form);

        verify(options).saveAll(argThat(saved -> {
            int count = 0;
            int correct = 0;
            for (AnswerOption option : saved) {
                count++;
                if (option.isCorrect()) correct++;
            }
            return count == 4 && correct == 1;
        }));
    }

    @Test
    void addingDuplicateQuestionPositionIsRejected() {
        when(questions.existsByQuizIdAndPosition(2L, 1)).thenReturn(true);
        assertThrows(DomainException.class, () -> service.add(2L, validForm()));
        verify(questions, never()).save(any(Question.class));
    }

    private QuestionForm validForm() {
        QuestionForm form = new QuestionForm();
        form.setPrompt("Question?");
        form.setMarks(2);
        form.setPosition(1);
        form.setOptions(List.of("A", "B", "C", "D"));
        form.setCorrectPosition(3);
        return form;
    }
}
