package com.quizarena.model;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "quiz_attempt",
        uniqueConstraints = @UniqueConstraint(name = "uk_attempt_user_quiz", columnNames = {"user_id", "quiz_id"}),
        indexes = @Index(name = "ix_attempt_quiz_status_score", columnList = "quiz_id, status, score"))
public class QuizAttempt extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz;
    @Column(name = "started_at", nullable = false)
    private Instant startedAt;
    @Column(name = "deadline_at", nullable = false)
    private Instant deadlineAt;
    @Column(name = "submitted_at")
    private Instant submittedAt;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AttemptStatus status;
    @Column(name = "max_score", nullable = false)
    private int maxScore;
    private Integer score;
    @Column(name = "correct_count")
    private Integer correctCount;
    @Column(name = "incorrect_count")
    private Integer incorrectCount;
    @Column(name = "unanswered_count")
    private Integer unansweredCount;
    @Column(name = "completion_seconds")
    private Long completionSeconds;

    protected QuizAttempt() {
    }

    public QuizAttempt(User user, Quiz quiz, Instant startedAt, Instant deadlineAt, int maxScore) {
        this.user = user;
        this.quiz = quiz;
        this.startedAt = startedAt;
        this.deadlineAt = deadlineAt;
        this.maxScore = maxScore;
        this.status = AttemptStatus.ACTIVE;
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public Quiz getQuiz() { return quiz; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getDeadlineAt() { return deadlineAt; }
    public Instant getSubmittedAt() { return submittedAt; }
    public AttemptStatus getStatus() { return status; }
    public int getMaxScore() { return maxScore; }
    public Integer getScore() { return score; }
    public Integer getCorrectCount() { return correctCount; }
    public Integer getIncorrectCount() { return incorrectCount; }
    public Integer getUnansweredCount() { return unansweredCount; }
    public Long getCompletionSeconds() { return completionSeconds; }

    public void finish(AttemptStatus status, Instant submittedAt, int score,
                       int correct, int incorrect, int unanswered, long completionSeconds) {
        if (this.status != AttemptStatus.ACTIVE) return;
        this.status = status;
        this.submittedAt = submittedAt;
        this.score = score;
        this.correctCount = correct;
        this.incorrectCount = incorrect;
        this.unansweredCount = unanswered;
        this.completionSeconds = completionSeconds;
    }
}
