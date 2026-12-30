package com.quizarena.service;

import com.quizarena.dto.QuizForm;
import com.quizarena.model.Quiz;
import com.quizarena.model.User;
import com.quizarena.model.Difficulty;

import java.util.List;

public interface QuizService {
    Quiz create(QuizForm form, User admin);
    Quiz update(Long id, QuizForm form);
    List<Quiz> all();
    List<Quiz> published(String search, String category, Difficulty difficulty);
    Quiz require(Long id);
    Quiz requireForUpdate(Long id);
    void publish(Long id);
    void unpublish(Long id);
    void close(Long id);
    void delete(Long id);
    long total();
    long publishedCount();
    long draftCount();
    long closedCount();
}
