package com.quizarena.serviceImpl;

import com.quizarena.exception.DomainException;
import com.quizarena.model.AttemptStatus;
import com.quizarena.model.Quiz;
import com.quizarena.repository.QuizAttemptRepository;
import com.quizarena.repository.QuizRepository;
import com.quizarena.service.LeaderboardService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class LeaderboardServiceImpl implements LeaderboardService {
    private final QuizRepository quizzes;
    private final QuizAttemptRepository attempts;

    public LeaderboardServiceImpl(QuizRepository quizzes, QuizAttemptRepository attempts) {
        this.quizzes = quizzes;
        this.attempts = attempts;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeaderboardEntry> forQuiz(Long quizId) {
        Quiz quiz = quizzes.findById(quizId).orElseThrow(() -> new DomainException("Quiz was not found."));
        var completed = attempts.findByQuizIdAndStatusInOrderByScoreDescCompletionSecondsAsc(
                quiz.getId(), List.of(AttemptStatus.SUBMITTED, AttemptStatus.EXPIRED));
        List<LeaderboardEntry> result = new ArrayList<>();
        Integer priorScore = null;
        Long priorTime = null;
        int currentRank = 0;
        for (int i = 0; i < completed.size(); i++) {
            var attempt = completed.get(i);
            if (!attempt.getScore().equals(priorScore) || !attempt.getCompletionSeconds().equals(priorTime)) {
                currentRank = i + 1;
            }
            result.add(new LeaderboardEntry(currentRank, attempt.getUser().getDisplayName(),
                    attempt.getScore(), attempt.getMaxScore(), attempt.getCompletionSeconds()));
            priorScore = attempt.getScore();
            priorTime = attempt.getCompletionSeconds();
        }
        return result;
    }
}
