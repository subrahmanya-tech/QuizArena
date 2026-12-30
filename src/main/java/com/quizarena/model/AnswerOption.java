package com.quizarena.model;

import jakarta.persistence.*;

@Entity
@Table(name = "answer_option", uniqueConstraints =
        @UniqueConstraint(name = "uk_option_question_position", columnNames = {"question_id", "position"}))
public class AnswerOption extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String text;
    @Column(nullable = false)
    private int position;
    @Column(name = "is_correct", nullable = false)
    private boolean correct;

    protected AnswerOption() {
    }

    public AnswerOption(Question question, String text, int position, boolean correct) {
        this.question = question;
        this.text = text;
        this.position = position;
        this.correct = correct;
    }

    public Long getId() { return id; }
    public Question getQuestion() { return question; }
    public String getText() { return text; }
    public int getPosition() { return position; }
    public boolean isCorrect() { return correct; }
    public void setText(String text) { this.text = text; }
    public void setPosition(int position) { this.position = position; }
    public void setCorrect(boolean correct) { this.correct = correct; }
}
