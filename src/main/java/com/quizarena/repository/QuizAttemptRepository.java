package com.quizarena.repository;

import com.quizarena.model.AttemptStatus;
import com.quizarena.model.QuizAttempt;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {
    boolean existsByUserIdAndQuizId(Long userId, Long quizId);
    Optional<QuizAttempt> findByIdAndUserId(Long id, Long userId);
    @EntityGraph(attributePaths = {"quiz", "user"})
    List<QuizAttempt> findByUserIdOrderByStartedAtDesc(Long userId);
    @EntityGraph(attributePaths = {"quiz", "user"})
    List<QuizAttempt> findAllByOrderByStartedAtDesc();
    List<QuizAttempt> findByQuizIdAndStatusOrderByScoreDescCompletionSecondsAsc(
            Long quizId, AttemptStatus status);
    List<QuizAttempt> findByQuizIdAndStatusInOrderByScoreDescCompletionSecondsAsc(
            Long quizId, List<AttemptStatus> statuses);
    long countByStatus(AttemptStatus status);
    long countByUserId(Long userId);
    long countByUserIdAndStatus(Long userId, AttemptStatus status);
    long countByQuizId(Long quizId);
    long countByQuizIdAndStatus(Long quizId, AttemptStatus status);
    @Query("select a.id from QuizAttempt a where a.quiz.id = :quizId and a.status = :status")
    List<Long> findIdsByQuizIdAndStatus(@Param("quizId") Long quizId, @Param("status") AttemptStatus status);
    long countByQuizIdAndStatusAndScoreGreaterThan(Long quizId, AttemptStatus status, Integer score);
    @EntityGraph(attributePaths = {"user"})
    List<QuizAttempt> findByStatusAndDeadlineAtLessThanEqual(AttemptStatus status, Instant deadlineAt);
    @Query("select a.id from QuizAttempt a where a.status = :status and a.deadlineAt <= :deadlineAt "
            + "order by a.deadlineAt asc")
    List<Long> findDueAttemptIds(@Param("status") AttemptStatus status, @Param("deadlineAt") Instant deadlineAt);

    @EntityGraph(attributePaths = {"user", "quiz"})
    @Query("select a from QuizAttempt a where "
            + "(:status is null or a.status = :status) and "
            + "(:quizId is null or a.quiz.id = :quizId) and "
            + "(:term = '' or lower(a.user.username) like lower(concat('%', :term, '%')) "
            + "or lower(a.user.email) like lower(concat('%', :term, '%')) "
            + "or lower(a.user.displayName) like lower(concat('%', :term, '%')) "
            + "or lower(a.quiz.title) like lower(concat('%', :term, '%'))) "
            + "order by a.startedAt desc")
    List<QuizAttempt> searchAdminResults(@Param("status") AttemptStatus status, @Param("quizId") Long quizId,
                                         @Param("term") String term);

    @Query("select avg(a.score) from QuizAttempt a where a.status in :statuses and "
            + "(:quizId is null or a.quiz.id = :quizId) and "
            + "(:term = '' or lower(a.user.username) like lower(concat('%', :term, '%')) "
            + "or lower(a.user.email) like lower(concat('%', :term, '%')) "
            + "or lower(a.user.displayName) like lower(concat('%', :term, '%')) "
            + "or lower(a.quiz.title) like lower(concat('%', :term, '%')))")
    Double averageScore(@Param("statuses") List<AttemptStatus> statuses, @Param("quizId") Long quizId,
                        @Param("term") String term);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"quiz", "user"})
    @Query("select a from QuizAttempt a where a.id = :id")
    Optional<QuizAttempt> findByIdForUpdate(@Param("id") Long id);
}
