package com.quizarena.serviceImpl;

import com.quizarena.dto.AttemptQuestionView;
import com.quizarena.dto.AttemptResultView;
import com.quizarena.exception.DomainException;
import com.quizarena.model.*;
import com.quizarena.repository.*;
import com.quizarena.service.AttemptService;
import com.quizarena.time.QuizAvailability;
import org.springframework.stereotype.Service;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
public class AttemptServiceImpl implements AttemptService {
    private final QuizRepository quizzes;
    private final UserRepository users;
    private final QuestionRepository questions;
    private final AnswerOptionRepository options;
    private final QuizAttemptRepository attempts;
    private final UserAnswerRepository answers;
    private final Clock clock;

    public AttemptServiceImpl(QuizRepository quizzes, UserRepository users, QuestionRepository questions,
                              AnswerOptionRepository options, QuizAttemptRepository attempts,
                              UserAnswerRepository answers, Clock clock) {
        this.quizzes = quizzes;
        this.users = users;
        this.questions = questions;
        this.options = options;
        this.attempts = attempts;
        this.answers = answers;
        this.clock = clock;
    }

    @Override
    @Transactional
    public QuizAttempt start(Long quizId, Long userId) {
        Quiz quiz = quizzes.findByIdForUpdate(quizId).orElseThrow(() -> new DomainException("Quiz was not found."));
        User user = users.findById(userId).orElseThrow(() -> new DomainException("User was not found."));
        if (user.getRole() != Role.USER) throw new DomainException("Only USER accounts can participate.");
        if (!user.isEnabled()) throw new DomainException("This participant account is disabled.");
        Instant now = clock.instant();
        if (quiz.getStatus() != QuizStatus.PUBLISHED
                || !QuizAvailability.isAvailableAt(quiz.getStartsAt(), quiz.getEndsAt(), now)) {
            throw new DomainException("This quiz is not currently available.");
        }
        if (attempts.existsByUserIdAndQuizId(userId, quizId)) {
            throw new DomainException("You have already used your attempt for this quiz.");
        }
        List<Question> quizQuestions = questions.findByQuizIdOrderByPositionAsc(quizId);
        if (quizQuestions.isEmpty()) throw new DomainException("This quiz has no questions.");
        int maxScore = quizQuestions.stream().mapToInt(Question::getMarks).sum();
        Instant deadline = now.plusSeconds(quiz.getDurationMinutes() * 60L);
        if (deadline.isAfter(quiz.getEndsAt())) deadline = quiz.getEndsAt();
        return attempts.save(new QuizAttempt(user, quiz, now, deadline, maxScore));
    }

    @Override
    @Transactional
    public boolean saveAnswer(Long attemptId, Long userId, Long questionId, Long optionId) {
        QuizAttempt attempt = requireOwnedForUpdate(attemptId, userId);
        if (attempt.getStatus() != AttemptStatus.ACTIVE) {
            throw new DomainException("This attempt is no longer active.");
        }
        if (!clock.instant().isBefore(attempt.getDeadlineAt())) {
            finalizeAttempt(attempt, true);
            return false;
        }
        Question question = questions.findById(questionId)
                .orElseThrow(() -> new DomainException("Question was not found."));
        if (!question.getQuiz().getId().equals(attempt.getQuiz().getId())) {
            throw new DomainException("Question does not belong to this quiz.");
        }
        UserAnswer answer = answers.findByAttemptIdAndQuestionId(attemptId, questionId).orElse(null);
        if (optionId == null) {
            if (answer != null) answers.delete(answer);
            return true;
        }
        AnswerOption option = options.findById(optionId)
                .orElseThrow(() -> new DomainException("Option was not found."));
        if (!option.getQuestion().getId().equals(questionId)) {
            throw new DomainException("That option does not belong to the selected question.");
        }
        if (answer == null) {
            answers.save(new UserAnswer(attempt, question, option, clock.instant()));
        } else {
            answer.setSelectedOption(option);
            answer.setAnsweredAt(clock.instant());
        }
        return true;
    }

    @Override
    @Transactional
    public QuizAttempt submit(Long attemptId, Long userId) {
        QuizAttempt attempt = requireOwnedForUpdate(attemptId, userId);
        if (attempt.getStatus() == AttemptStatus.ACTIVE) {
            finalizeAttempt(attempt, !clock.instant().isBefore(attempt.getDeadlineAt()));
        }
        return attempt;
    }

    @Override
    @Transactional
    public QuizAttempt result(Long attemptId, Long userId) {
        QuizAttempt attempt = requireOwnedForUpdate(attemptId, userId);
        if (attempt.getStatus() == AttemptStatus.ACTIVE && !clock.instant().isBefore(attempt.getDeadlineAt())) {
            finalizeAttempt(attempt, true);
        }
        if (attempt.getStatus() == AttemptStatus.ACTIVE) {
            throw new DomainException("The result is available after submission.");
        }
        return attempt;
    }

    @Override
    @Transactional
    public QuizAttempt open(Long attemptId, Long userId) {
        QuizAttempt attempt = requireOwnedForUpdate(attemptId, userId);
        if (attempt.getStatus() == AttemptStatus.ACTIVE && !clock.instant().isBefore(attempt.getDeadlineAt())) {
            finalizeAttempt(attempt, true);
        }
        return attempt;
    }

    @Override
    @Transactional
    public QuizAttempt adminResult(Long attemptId) {
        QuizAttempt attempt = attempts.findByIdForUpdate(attemptId)
                .orElseThrow(() -> new DomainException("Attempt was not found."));
        if (attempt.getStatus() == AttemptStatus.ACTIVE && !clock.instant().isBefore(attempt.getDeadlineAt())) {
            finalizeAttempt(attempt, true);
        }
        if (attempt.getStatus() == AttemptStatus.ACTIVE) {
            throw new DomainException("An active attempt has no final result yet.");
        }
        return attempt;
    }

    @Override
    @Transactional
    public boolean expireIfDue(Long attemptId) {
        QuizAttempt attempt = attempts.findByIdForUpdate(attemptId)
                .orElseThrow(() -> new DomainException("Attempt was not found."));
        if (attempt.getStatus() != AttemptStatus.ACTIVE || clock.instant().isBefore(attempt.getDeadlineAt())) {
            return false;
        }
        finalizeAttempt(attempt, true);
        return true;
    }

    @Override
    @Transactional
    public void expireForQuizClosure(Long attemptId) {
        QuizAttempt attempt = attempts.findByIdForUpdate(attemptId)
                .orElseThrow(() -> new DomainException("Attempt was not found."));
        if (attempt.getStatus() == AttemptStatus.ACTIVE) {
            finalizeAttempt(attempt, true);
        }
    }

    @Transactional(readOnly = true)
    public List<AttemptQuestionView> questionsFor(QuizAttempt attempt) {
        Map<Long, Long> selected = new HashMap<>();
        for (UserAnswer answer : answers.findByAttemptId(attempt.getId())) {
            if (answer.getSelectedOption() != null) {
                selected.put(answer.getQuestion().getId(), answer.getSelectedOption().getId());
            }
        }
        List<AttemptQuestionView> result = new ArrayList<>();
        for (Question question : questions.findByQuizIdOrderByPositionAsc(attempt.getQuiz().getId())) {
            List<AttemptQuestionView.OptionView> optionViews = options.findByQuestionIdOrderByPositionAsc(question.getId())
                    .stream().map(o -> new AttemptQuestionView.OptionView(o.getId(), o.getText(), o.getPosition())).toList();
            result.add(new AttemptQuestionView(question.getId(), question.getPrompt(), question.getMarks(),
                    question.getPosition(), optionViews, selected.get(question.getId())));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public AttemptResultView resultView(QuizAttempt attempt) {
        List<AttemptResultView.AnswerResult> rows = new ArrayList<>();
        for (Question question : questions.findByQuizIdOrderByPositionAsc(attempt.getQuiz().getId())) {
            AnswerOption correct = options.findByQuestionIdOrderByPositionAsc(question.getId()).stream()
                    .filter(AnswerOption::isCorrect).findFirst().orElseThrow();
            UserAnswer answer = answers.findByAttemptIdAndQuestionId(attempt.getId(), question.getId()).orElse(null);
            AnswerOption selected = answer == null ? null : answer.getSelectedOption();
            rows.add(new AttemptResultView.AnswerResult(question.getPrompt(),
                    selected == null ? "Not answered" : selected.getText(), correct.getText(),
                    selected != null && selected.isCorrect()));
        }
        var ranking = attempts.findByQuizIdAndStatusInOrderByScoreDescCompletionSecondsAsc(
                attempt.getQuiz().getId(), List.of(AttemptStatus.SUBMITTED, AttemptStatus.EXPIRED));
        int rank = 0;
        Integer priorScore = null;
        Long priorTime = null;
        for (int i = 0; i < ranking.size(); i++) {
            QuizAttempt rankedAttempt = ranking.get(i);
            if (!rankedAttempt.getScore().equals(priorScore)
                    || !rankedAttempt.getCompletionSeconds().equals(priorTime)) {
                rank = i + 1;
            }
            if (rankedAttempt.getId().equals(attempt.getId())) break;
            priorScore = rankedAttempt.getScore();
            priorTime = rankedAttempt.getCompletionSeconds();
        }
        return new AttemptResultView(attempt.getId(), attempt.getQuiz().getId(), attempt.getQuiz().getTitle(), attempt.getScore(),
                attempt.getMaxScore(), rank, attempt.getCorrectCount(), attempt.getIncorrectCount(),
                attempt.getUnansweredCount(), attempt.getCompletionSeconds(), rows);
    }

    private QuizAttempt requireOwnedForUpdate(Long attemptId, Long userId) {
        QuizAttempt attempt = attempts.findByIdForUpdate(attemptId)
                .orElseThrow(() -> new DomainException("Attempt was not found."));
        if (!attempt.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You do not have access to this attempt.");
        }
        if (!attempt.getUser().isEnabled()) {
            throw new AccessDeniedException("This participant account is disabled.");
        }
        return attempt;
    }

    private void finalizeAttempt(QuizAttempt attempt, boolean expired) {
        if (attempt.getStatus() != AttemptStatus.ACTIVE) return;
        List<Question> quizQuestions = questions.findByQuizIdOrderByPositionAsc(attempt.getQuiz().getId());
        int score = 0;
        int correct = 0;
        int answered = 0;
        for (Question question : quizQuestions) {
            UserAnswer answer = answers.findByAttemptIdAndQuestionId(attempt.getId(), question.getId()).orElse(null);
            if (answer != null && answer.getSelectedOption() != null) {
                answered++;
                if (answer.getSelectedOption().isCorrect()) {
                    correct++;
                    score += question.getMarks();
                }
            }
        }
        int incorrect = answered - correct;
        int unanswered = quizQuestions.size() - answered;
        Instant end = clock.instant();
        long seconds = Math.max(0, Duration.between(attempt.getStartedAt(),
                end.isAfter(attempt.getDeadlineAt()) ? attempt.getDeadlineAt() : end).getSeconds());
        attempt.finish(expired ? AttemptStatus.EXPIRED : AttemptStatus.SUBMITTED, end,
                score, correct, incorrect, unanswered, seconds);
    }
}
