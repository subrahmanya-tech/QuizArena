package com.quizarena.service;

import com.quizarena.model.AttemptStatus;
import com.quizarena.model.QuizAttempt;

import java.util.List;

public interface AdminReportService {
    List<QuizAttempt> searchResults(String search, AttemptStatus status, Long quizId);
    Double averageScore(String search, Long quizId);
}
