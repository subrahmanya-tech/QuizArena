package com.quizarena.service;

import com.quizarena.dto.QuestionForm;
import com.quizarena.model.Question;

import java.util.List;

public interface QuestionService {
    Question add(Long quizId, QuestionForm form);
    Question update(Long questionId, QuestionForm form);
    List<Question> forQuiz(Long quizId);
    Question require(Long questionId);
    Long delete(Long questionId);
}
