package com.quizarena.dto;

import java.util.List;

public record AttemptResultView(long id, long quizId, String quizTitle, int score, int maxScore, int rank, int correct,
                                int incorrect, int unanswered, long completionSeconds,
                                List<AnswerResult> answers) {
    public double percentage() {
        return maxScore == 0 ? 0 : (100.0 * score) / maxScore;
    }

    public record AnswerResult(String prompt, String selectedText, String correctText, boolean correct) {
    }
}
