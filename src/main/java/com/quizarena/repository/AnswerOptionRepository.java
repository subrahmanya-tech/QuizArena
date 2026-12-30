package com.quizarena.repository;

import com.quizarena.model.AnswerOption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnswerOptionRepository extends JpaRepository<AnswerOption, Long> {
    List<AnswerOption> findByQuestionIdOrderByPositionAsc(Long questionId);
    long countByQuestionId(Long questionId);
    long countByQuestionIdAndCorrectTrue(Long questionId);
}
