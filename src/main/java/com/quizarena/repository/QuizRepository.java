package com.quizarena.repository;

import com.quizarena.model.Difficulty;
import com.quizarena.model.Quiz;
import com.quizarena.model.QuizStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface QuizRepository extends JpaRepository<Quiz, Long> {
    List<Quiz> findAllByOrderByCreatedAtDesc();
    List<Quiz> findByStatusOrderByStartsAtAsc(QuizStatus status);
    List<Quiz> findByStatusAndTitleContainingIgnoreCaseOrderByStartsAtAsc(QuizStatus status, String title);
    List<Quiz> findByStatusAndCategoryIgnoreCaseOrderByStartsAtAsc(QuizStatus status, String category);
    List<Quiz> findByStatusAndDifficultyOrderByStartsAtAsc(QuizStatus status, Difficulty difficulty);
    List<Quiz> findByStatusAndTitleContainingIgnoreCaseAndCategoryIgnoreCaseOrderByStartsAtAsc(
            QuizStatus status, String title, String category);
    @Query("select q from Quiz q where q.status = :status "
            + "and (:search = '' or lower(q.title) like lower(concat('%', :search, '%'))) "
            + "and (:category = '' or lower(q.category) = lower(:category)) "
            + "and (:difficulty is null or q.difficulty = :difficulty) order by q.startsAt asc")
    List<Quiz> searchPublished(@Param("status") QuizStatus status, @Param("search") String search,
                               @Param("category") String category, @Param("difficulty") Difficulty difficulty);
    long countByStatus(QuizStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from Quiz q where q.id = :id")
    Optional<Quiz> findByIdForUpdate(@Param("id") Long id);
}
