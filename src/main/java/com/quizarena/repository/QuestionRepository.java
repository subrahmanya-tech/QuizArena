package com.quizarena.repository;

import com.quizarena.model.Question;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {
    List<Question> findByQuizIdOrderByPositionAsc(Long quizId);
    long countByQuizId(Long quizId);
    boolean existsByQuizIdAndPosition(Long quizId, int position);
    boolean existsByQuizIdAndPositionAndIdNot(Long quizId, int position, Long id);
}
