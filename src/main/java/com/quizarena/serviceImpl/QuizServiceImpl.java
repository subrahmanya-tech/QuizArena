package com.quizarena.serviceImpl;

import com.quizarena.dto.QuizForm;
import com.quizarena.exception.DomainException;
import com.quizarena.model.*;
import com.quizarena.repository.AnswerOptionRepository;
import com.quizarena.repository.QuestionRepository;
import com.quizarena.repository.QuizAttemptRepository;
import com.quizarena.repository.QuizRepository;
import com.quizarena.service.QuizService;
import com.quizarena.service.AttemptService;
import com.quizarena.time.QuizAvailability;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class QuizServiceImpl implements QuizService {
    private final QuizRepository quizzes;
    private final QuestionRepository questions;
    private final AnswerOptionRepository options;
    private final QuizAttemptRepository attempts;
    private final AttemptService attemptService;

    public QuizServiceImpl(QuizRepository quizzes, QuestionRepository questions,
                           AnswerOptionRepository options, QuizAttemptRepository attempts,
                           AttemptService attemptService) {
        this.quizzes = quizzes;
        this.questions = questions;
        this.options = options;
        this.attempts = attempts;
        this.attemptService = attemptService;
    }

    @Override
    @Transactional
    public Quiz create(QuizForm form, User admin) {
        validateDates(form);
        return quizzes.save(new Quiz(form.getTitle().trim(), form.getDescription().trim(),
                form.getCategory().trim(), form.getDifficulty(), form.getDurationMinutes(),
                QuizAvailability.toInstant(form.getStartsAt()), QuizAvailability.toInstant(form.getEndsAt()), admin));
    }

    @Override
    @Transactional
    public Quiz update(Long id, QuizForm form) {
        Quiz quiz = requireForUpdate(id);
        if (quiz.getStatus() != QuizStatus.DRAFT) {
            throw new DomainException("Only draft quizzes can be edited. Unpublish the quiz first.");
        }
        if (attempts.countByQuizId(id) > 0) {
            throw new DomainException("Quiz details cannot change after an attempt has started.");
        }
        validateDates(form);
        quiz.setTitle(form.getTitle().trim());
        quiz.setDescription(form.getDescription().trim());
        quiz.setCategory(form.getCategory().trim());
        quiz.setDifficulty(form.getDifficulty());
        quiz.setDurationMinutes(form.getDurationMinutes());
        quiz.setStartsAt(QuizAvailability.toInstant(form.getStartsAt()));
        quiz.setEndsAt(QuizAvailability.toInstant(form.getEndsAt()));
        return quiz;
    }

    private void validateDates(QuizForm form) {
        if (form == null || form.getTitle() == null || form.getTitle().isBlank()
                || form.getTitle().length() > 180 || form.getDescription() == null
                || form.getDescription().isBlank() || form.getCategory() == null
                || form.getCategory().isBlank() || form.getCategory().length() > 80
                || form.getDifficulty() == null || form.getDurationMinutes() < 1
                || form.getDurationMinutes() > 300 || form.getStartsAt() == null || form.getEndsAt() == null) {
            throw new DomainException("Quiz details are incomplete or invalid.");
        }
        if (!form.getEndsAt().isAfter(form.getStartsAt())) {
            throw new DomainException("The quiz end time must be after its start time.");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<Quiz> all() {
        return quizzes.findAllByOrderByCreatedAtDesc();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Quiz> published(String search, String category, Difficulty difficulty) {
        String s = search == null ? "" : search.trim();
        String c = category == null ? "" : category.trim();
        return quizzes.searchPublished(QuizStatus.PUBLISHED, s, c, difficulty);
    }

    @Override
    @Transactional(readOnly = true)
    public Quiz require(Long id) {
        return quizzes.findById(id).orElseThrow(() -> new DomainException("Quiz was not found."));
    }

    @Override
    @Transactional
    public void publish(Long id) {
        Quiz quiz = requireForUpdate(id);
        if (quiz.getStatus() != QuizStatus.DRAFT) {
            throw new DomainException("Only draft quizzes can be published.");
        }
        List<Question> list = questions.findByQuizIdOrderByPositionAsc(id);
        if (list.isEmpty()) throw new DomainException("Add at least one question before publishing.");
        if (quiz.getDurationMinutes() < 1 || !quiz.getEndsAt().isAfter(quiz.getStartsAt())) {
            throw new DomainException("Quiz duration and availability dates must be valid.");
        }
        for (Question question : list) {
            if (options.countByQuestionId(question.getId()) != 4
                    || options.countByQuestionIdAndCorrectTrue(question.getId()) != 1) {
                throw new DomainException("Each question must have exactly four options and one correct answer.");
            }
        }
        quiz.setStatus(QuizStatus.PUBLISHED);
    }

    @Override
    @Transactional
    public void unpublish(Long id) {
        Quiz quiz = requireForUpdate(id);
        if (quiz.getStatus() != QuizStatus.PUBLISHED) {
            throw new DomainException("Only published quizzes can be returned to draft.");
        }
        if (attempts.countByQuizId(id) > 0) {
            throw new DomainException("A quiz with attempts cannot be unpublished; close it instead.");
        }
        quiz.setStatus(QuizStatus.DRAFT);
    }

    @Override
    @Transactional
    public void close(Long id) {
        Quiz quiz = quizzes.findByIdForUpdate(id)
                .orElseThrow(() -> new DomainException("Quiz was not found."));
        if (quiz.getStatus() != QuizStatus.PUBLISHED) {
            throw new DomainException("Only published quizzes can be closed.");
        }
        quiz.setStatus(QuizStatus.CLOSED);
        attempts.findIdsByQuizIdAndStatus(id, AttemptStatus.ACTIVE)
                .forEach(attemptService::expireForQuizClosure);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Quiz quiz = requireForUpdate(id);
        if (attempts.countByQuizId(id) > 0) {
            throw new DomainException("A quiz with attempts cannot be deleted. Close it to preserve results.");
        }
        quizzes.delete(quiz);
    }

    @Override public long total() { return quizzes.count(); }
    @Override public long publishedCount() { return quizzes.countByStatus(QuizStatus.PUBLISHED); }
    @Override public long draftCount() { return quizzes.countByStatus(QuizStatus.DRAFT); }
    @Override public long closedCount() { return quizzes.countByStatus(QuizStatus.CLOSED); }

    @Override
    @Transactional
    public Quiz requireForUpdate(Long id) {
        return quizzes.findByIdForUpdate(id).orElseThrow(() -> new DomainException("Quiz was not found."));
    }
}
