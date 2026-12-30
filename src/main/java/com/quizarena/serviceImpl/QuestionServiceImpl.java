package com.quizarena.serviceImpl;

import com.quizarena.dto.QuestionForm;
import com.quizarena.exception.DomainException;
import com.quizarena.model.AnswerOption;
import com.quizarena.model.Question;
import com.quizarena.model.Quiz;
import com.quizarena.model.QuizStatus;
import com.quizarena.repository.AnswerOptionRepository;
import com.quizarena.repository.QuestionRepository;
import com.quizarena.repository.QuizAttemptRepository;
import com.quizarena.service.QuestionService;
import com.quizarena.service.QuizService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class QuestionServiceImpl implements QuestionService {
    private final QuizService quizService;
    private final QuestionRepository questions;
    private final AnswerOptionRepository options;
    private final QuizAttemptRepository attempts;

    public QuestionServiceImpl(QuizService quizService, QuestionRepository questions,
                               AnswerOptionRepository options, QuizAttemptRepository attempts) {
        this.quizService = quizService;
        this.questions = questions;
        this.options = options;
        this.attempts = attempts;
    }

    @Override
    @Transactional
    public Question add(Long quizId, QuestionForm form) {
        Quiz quiz = ensureEditable(quizId);
        validateForm(form);
        if (questions.existsByQuizIdAndPosition(quizId, form.getPosition())) {
            throw new DomainException("That question position is already in use.");
        }
        Question question = questions.save(new Question(quiz, form.getPrompt().trim(), form.getMarks(), form.getPosition()));
        List<AnswerOption> optionList = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            optionList.add(new AnswerOption(question, form.getOptions().get(i).trim(), i + 1,
                    form.getCorrectPosition() == i + 1));
        }
        options.saveAll(optionList);
        return question;
    }

    @Override
    @Transactional
    public Question update(Long questionId, QuestionForm form) {
        Question question = questions.findById(questionId)
                .orElseThrow(() -> new DomainException("Question was not found."));
        ensureEditable(question.getQuiz().getId());
        validateForm(form);
        if (questions.existsByQuizIdAndPositionAndIdNot(
                question.getQuiz().getId(), form.getPosition(), questionId)) {
            throw new DomainException("That question position is already in use.");
        }
        question.setPrompt(form.getPrompt().trim());
        question.setMarks(form.getMarks());
        question.setPosition(form.getPosition());
        List<AnswerOption> current = options.findByQuestionIdOrderByPositionAsc(questionId);
        if (current.size() != 4) {
            throw new DomainException("This question does not have four options. Delete and recreate it.");
        }
        for (int i = 0; i < current.size(); i++) {
            AnswerOption option = current.get(i);
            option.setText(form.getOptions().get(i).trim());
            option.setPosition(i + 1);
            option.setCorrect(form.getCorrectPosition() == i + 1);
        }
        return question;
    }

    private void validateForm(QuestionForm form) {
        if (form == null || form.getPrompt() == null || form.getPrompt().isBlank()
                || form.getMarks() <= 0 || form.getPosition() <= 0
                || form.getOptions() == null || form.getOptions().size() != 4
                || form.getOptions().stream().anyMatch(value -> value == null || value.isBlank())) {
            throw new DomainException("Enter a question, positive marks and position, and exactly four non-empty options.");
        }
        if (form.getCorrectPosition() == null || form.getCorrectPosition() < 1 || form.getCorrectPosition() > 4) {
            throw new DomainException("Select exactly one correct option.");
        }
    }

    private Quiz ensureEditable(Long quizId) {
        Quiz quiz = quizService.requireForUpdate(quizId);
        if (quiz.getStatus() != QuizStatus.DRAFT) {
            throw new DomainException("Only draft quizzes can have questions changed.");
        }
        if (attempts.countByQuizId(quiz.getId()) > 0) {
            throw new DomainException("Questions cannot change after an attempt has started.");
        }
        return quiz;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Question> forQuiz(Long quizId) {
        quizService.require(quizId);
        return questions.findByQuizIdOrderByPositionAsc(quizId);
    }

    @Override
    @Transactional(readOnly = true)
    public Question require(Long questionId) {
        return questions.findById(questionId)
                .orElseThrow(() -> new DomainException("Question was not found."));
    }

    @Override
    @Transactional
    public Long delete(Long questionId) {
        Question question = questions.findById(questionId)
                .orElseThrow(() -> new DomainException("Question was not found."));
        ensureEditable(question.getQuiz().getId());
        Long quizId = question.getQuiz().getId();
        questions.delete(question);
        return quizId;
    }
}
