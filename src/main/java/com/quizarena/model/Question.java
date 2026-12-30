package com.quizarena.model;

import jakarta.persistence.*;

@Entity
@Table(name = "question", uniqueConstraints =
        @UniqueConstraint(name = "uk_question_quiz_position", columnNames = {"quiz_id", "position"}))
public class Question extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String prompt;
    @Column(nullable = false)
    private int marks;
    @Column(nullable = false)
    private int position;

    protected Question() {
    }

    public Question(Quiz quiz, String prompt, int marks, int position) {
        this.quiz = quiz;
        this.prompt = prompt;
        this.marks = marks;
        this.position = position;
    }

    public Long getId() { return id; }
    public Quiz getQuiz() { return quiz; }
    public String getPrompt() { return prompt; }
    public int getMarks() { return marks; }
    public int getPosition() { return position; }
    public void setPrompt(String prompt) { this.prompt = prompt; }
    public void setMarks(int marks) { this.marks = marks; }
    public void setPosition(int position) { this.position = position; }
}
