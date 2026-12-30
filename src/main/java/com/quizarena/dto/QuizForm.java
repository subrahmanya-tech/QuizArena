package com.quizarena.dto;

import com.quizarena.model.Difficulty;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

public class QuizForm {
    @NotBlank @Size(max = 180)
    private String title;
    @NotBlank
    private String description;
    @NotBlank @Size(max = 80)
    private String category;
    @NotNull
    private Difficulty difficulty;
    @Min(1) @Max(300)
    private int durationMinutes = 15;
    @NotNull
    private LocalDateTime startsAt;
    @NotNull
    private LocalDateTime endsAt;

    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public Difficulty getDifficulty() { return difficulty; }
    public int getDurationMinutes() { return durationMinutes; }
    public LocalDateTime getStartsAt() { return startsAt; }
    public LocalDateTime getEndsAt() { return endsAt; }
    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setCategory(String category) { this.category = category; }
    public void setDifficulty(Difficulty difficulty) { this.difficulty = difficulty; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
    public void setStartsAt(LocalDateTime startsAt) { this.startsAt = startsAt; }
    public void setEndsAt(LocalDateTime endsAt) { this.endsAt = endsAt; }
}
