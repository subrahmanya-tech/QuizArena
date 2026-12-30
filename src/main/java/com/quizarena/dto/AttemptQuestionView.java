package com.quizarena.dto;

import java.util.List;

public record AttemptQuestionView(Long id, String prompt, int marks, int position,
                                  List<OptionView> options, Long selectedOptionId) {
    public record OptionView(Long id, String text, int position) {
    }
}
