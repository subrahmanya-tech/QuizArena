package com.quizarena.model;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "user_answer", uniqueConstraints =
        @UniqueConstraint(name = "uk_answer_attempt_question", columnNames = {"attempt_id", "question_id"}))
public class UserAnswer extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attempt_id", nullable = false)
    private QuizAttempt attempt;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;
    @Column(name = "quiz_id", nullable = false, updatable = false)
    private Long quizId;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "selected_option_id")
    private AnswerOption selectedOption;
    @Column(name = "answered_at", nullable = false)
    private Instant answeredAt;

    protected UserAnswer() {
    }

    public UserAnswer(QuizAttempt attempt, Question question, AnswerOption selectedOption, Instant answeredAt) {
        this.attempt = attempt;
        this.question = question;
        this.quizId = attempt.getQuiz().getId();
        this.selectedOption = selectedOption;
        this.answeredAt = answeredAt;
    }

    public Long getId() { return id; }
    public QuizAttempt getAttempt() { return attempt; }
    public Question getQuestion() { return question; }
    public AnswerOption getSelectedOption() { return selectedOption; }
    public Instant getAnsweredAt() { return answeredAt; }
    public void setSelectedOption(AnswerOption selectedOption) { this.selectedOption = selectedOption; }
    public void setAnsweredAt(Instant answeredAt) { this.answeredAt = answeredAt; }
}
