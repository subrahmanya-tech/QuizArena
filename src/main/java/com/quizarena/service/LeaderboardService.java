package com.quizarena.service;

import java.util.List;

public interface LeaderboardService {
    List<LeaderboardEntry> forQuiz(Long quizId);

    record LeaderboardEntry(int rank, String displayName, int score, int maxScore, long seconds) {
        public double percentage() {
            return maxScore == 0 ? 0 : (100.0 * score) / maxScore;
        }
    }
}
