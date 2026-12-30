package com.quizarena.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

public class QuestionForm {
    @NotBlank
    private String prompt;
    @Positive
    private int marks = 1;
    @Positive
    private int position = 1;
    @Size(min = 4, max = 4)
    private List<@NotBlank String> options = new ArrayList<>(List.of("", "", "", ""));
    @NotNull
    private Integer correctPosition;

    public String getPrompt() { return prompt; }
    public int getMarks() { return marks; }
    public int getPosition() { return position; }
    public List<String> getOptions() { return options; }
    public Integer getCorrectPosition() { return correctPosition; }
    public void setPrompt(String prompt) { this.prompt = prompt; }
    public void setMarks(int marks) { this.marks = marks; }
    public void setPosition(int position) { this.position = position; }
    public void setOptions(List<String> options) { this.options = options; }
    public void setCorrectPosition(Integer correctPosition) { this.correctPosition = correctPosition; }
}
