package com.quizarena.controller;

import com.quizarena.model.AttemptStatus;
import com.quizarena.repository.QuizAttemptRepository;
import com.quizarena.service.AttemptService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class AttemptExpiryJob {
    private static final Logger log = LoggerFactory.getLogger(AttemptExpiryJob.class);
    private final QuizAttemptRepository attempts;
    private final AttemptService attemptService;

    public AttemptExpiryJob(QuizAttemptRepository attempts, AttemptService attemptService) {
        this.attempts = attempts;
        this.attemptService = attemptService;
    }

    @Scheduled(fixedDelayString = "${quizarena.attempt-expiry-delay-ms:15000}")
    public void finalizeExpiredAttempts() {
        for (Long attemptId : attempts.findDueAttemptIds(AttemptStatus.ACTIVE, Instant.now())) {
            try {
                attemptService.expireIfDue(attemptId);
            } catch (DataAccessException exception) {
                log.error("Could not finalize expired quiz attempt {}. It will be retried on the next scheduler run.",
                        attemptId, exception);
            }
        }
    }
}
