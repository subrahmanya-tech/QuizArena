package com.quizarena.dto;

import com.quizarena.model.AnswerOption;
import com.quizarena.model.Question;

import java.util.List;

public record AdminQuestionView(Question question, List<AnswerOption> options) {
}
