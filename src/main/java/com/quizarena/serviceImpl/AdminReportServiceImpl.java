package com.quizarena.serviceImpl;

import com.quizarena.model.AttemptStatus;
import com.quizarena.model.QuizAttempt;
import com.quizarena.repository.QuizAttemptRepository;
import com.quizarena.service.AdminReportService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminReportServiceImpl implements AdminReportService {
    private static final List<AttemptStatus> COMPLETED = List.of(AttemptStatus.SUBMITTED, AttemptStatus.EXPIRED);
    private final QuizAttemptRepository attempts;

    public AdminReportServiceImpl(QuizAttemptRepository attempts) {
        this.attempts = attempts;
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuizAttempt> searchResults(String search, AttemptStatus status, Long quizId) {
        return attempts.searchAdminResults(status, quizId, normalize(search));
    }

    @Override
    @Transactional(readOnly = true)
    public Double averageScore(String search, Long quizId) {
        return attempts.averageScore(COMPLETED, quizId, normalize(search));
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
