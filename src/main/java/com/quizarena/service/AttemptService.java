package com.quizarena.service;

import com.quizarena.model.QuizAttempt;
import com.quizarena.dto.AttemptQuestionView;
import com.quizarena.dto.AttemptResultView;

import java.util.List;

public interface AttemptService {
    QuizAttempt start(Long quizId, Long userId);
    boolean saveAnswer(Long attemptId, Long userId, Long questionId, Long optionId);
    QuizAttempt submit(Long attemptId, Long userId);
    QuizAttempt result(Long attemptId, Long userId);
    QuizAttempt open(Long attemptId, Long userId);
    List<AttemptQuestionView> questionsFor(QuizAttempt attempt);
    AttemptResultView resultView(QuizAttempt attempt);
    QuizAttempt adminResult(Long attemptId);
    boolean expireIfDue(Long attemptId);
    void expireForQuizClosure(Long attemptId);
}
