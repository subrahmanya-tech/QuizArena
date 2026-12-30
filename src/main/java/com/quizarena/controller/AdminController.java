package com.quizarena.controller;

import com.quizarena.dto.AdminQuestionView;
import com.quizarena.dto.QuestionForm;
import com.quizarena.dto.QuizForm;
import com.quizarena.exception.DomainException;
import com.quizarena.model.Quiz;
import com.quizarena.model.AttemptStatus;
import com.quizarena.repository.AnswerOptionRepository;
import com.quizarena.repository.QuizAttemptRepository;
import com.quizarena.repository.UserRepository;
import com.quizarena.security.ArenaUserDetails;
import com.quizarena.service.QuestionService;
import com.quizarena.service.QuizService;
import com.quizarena.service.AttemptService;
import com.quizarena.service.AdminReportService;
import com.quizarena.service.UserService;
import com.quizarena.time.QuizAvailability;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.validation.Valid;

import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final QuizService quizzes;
    private final QuestionService questions;
    private final UserRepository users;
    private final QuizAttemptRepository attempts;
    private final AnswerOptionRepository options;
    private final AttemptService attemptService;
    private final AdminReportService reports;
    private final UserService userService;

    public AdminController(QuizService quizzes, QuestionService questions, UserRepository users,
                           QuizAttemptRepository attempts, AnswerOptionRepository options,
                           AttemptService attemptService, AdminReportService reports, UserService userService) {
        this.quizzes = quizzes;
        this.questions = questions;
        this.users = users;
        this.attempts = attempts;
        this.options = options;
        this.attemptService = attemptService;
        this.reports = reports;
        this.userService = userService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("usersCount", users.count());
        model.addAttribute("quizCount", quizzes.total());
        model.addAttribute("publishedCount", quizzes.publishedCount());
        model.addAttribute("draftCount", quizzes.draftCount());
        model.addAttribute("closedCount", quizzes.closedCount());
        model.addAttribute("attemptCount", attempts.count());
        model.addAttribute("recentQuizzes", quizzes.all().stream().limit(5).toList());
        model.addAttribute("recentUsers", users.findTop5ByOrderByCreatedAtDesc());
        return "admin/dashboard";
    }

    @GetMapping("/quizzes")
    public String quizList(Model model) {
        model.addAttribute("quizzes", quizzes.all());
        return "admin/quizzes";
    }

    @GetMapping("/quizzes/new")
    public String newQuiz(Model model) {
        model.addAttribute("form", new QuizForm());
        model.addAttribute("action", "/admin/quizzes");
        return "admin/quiz-form";
    }

    @PostMapping("/quizzes")
    public String createQuiz(@Valid @ModelAttribute("form") QuizForm form, BindingResult binding,
                             @AuthenticationPrincipal ArenaUserDetails admin, Model model,
                             RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("action", "/admin/quizzes");
            return "admin/quiz-form";
        }
        try {
            Quiz quiz = quizzes.create(form, users.findById(admin.getId())
                    .orElseThrow(() -> new DomainException("Administrator account was not found.")));
            redirect.addFlashAttribute("success", "Quiz draft created.");
            return "redirect:/admin/quizzes/" + quiz.getId() + "/questions";
        } catch (DomainException exception) {
            model.addAttribute("formError", exception.getMessage());
            model.addAttribute("action", "/admin/quizzes");
            return "admin/quiz-form";
        }
    }

    @GetMapping("/quizzes/{id}/edit")
    public String editQuiz(@PathVariable Long id, Model model) {
        Quiz quiz = quizzes.require(id);
        QuizForm form = new QuizForm();
        form.setTitle(quiz.getTitle());
        form.setDescription(quiz.getDescription());
        form.setCategory(quiz.getCategory());
        form.setDifficulty(quiz.getDifficulty());
        form.setDurationMinutes(quiz.getDurationMinutes());
        form.setStartsAt(QuizAvailability.toLocalDateTime(quiz.getStartsAt()));
        form.setEndsAt(QuizAvailability.toLocalDateTime(quiz.getEndsAt()));
        model.addAttribute("form", form);
        model.addAttribute("action", "/admin/quizzes/" + id);
        model.addAttribute("quizId", id);
        return "admin/quiz-form";
    }

    @PostMapping("/quizzes/{id}")
    public String updateQuiz(@PathVariable Long id, @Valid @ModelAttribute("form") QuizForm form,
                             BindingResult binding, Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("action", "/admin/quizzes/" + id);
            model.addAttribute("quizId", id);
            return "admin/quiz-form";
        }
        try {
            quizzes.update(id, form);
            redirect.addFlashAttribute("success", "Quiz updated.");
            return "redirect:/admin/quizzes";
        } catch (DomainException exception) {
            model.addAttribute("formError", exception.getMessage());
            model.addAttribute("action", "/admin/quizzes/" + id);
            model.addAttribute("quizId", id);
            return "admin/quiz-form";
        }
    }

    @PostMapping("/quizzes/{id}/publish")
    public String publish(@PathVariable Long id, RedirectAttributes redirect) {
        return action(id, redirect, () -> quizzes.publish(id), "Quiz published.");
    }

    @PostMapping("/quizzes/{id}/unpublish")
    public String unpublish(@PathVariable Long id, RedirectAttributes redirect) {
        return action(id, redirect, () -> quizzes.unpublish(id), "Quiz returned to draft.");
    }

    @PostMapping("/quizzes/{id}/close")
    public String close(@PathVariable Long id, RedirectAttributes redirect) {
        return action(id, redirect, () -> quizzes.close(id), "Quiz closed.");
    }

    @PostMapping("/quizzes/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        return action(id, redirect, () -> quizzes.delete(id), "Quiz deleted.");
    }

    @GetMapping("/quizzes/{id}/questions")
    public String questionList(@PathVariable Long id, Model model) {
        Quiz quiz = quizzes.require(id);
        var quizQuestions = questions.forQuiz(id);
        List<AdminQuestionView> list = quizQuestions.stream()
                .map(question -> new AdminQuestionView(question,
                        options.findByQuestionIdOrderByPositionAsc(question.getId()))).toList();
        model.addAttribute("quiz", quiz);
        model.addAttribute("questionViews", list);
        QuestionForm form = new QuestionForm();
        form.setPosition(quizQuestions.stream().mapToInt(question -> question.getPosition()).max().orElse(0) + 1);
        model.addAttribute("form", form);
        model.addAttribute("editable", quiz.getStatus() == com.quizarena.model.QuizStatus.DRAFT);
        return "admin/questions";
    }

    @GetMapping("/questions/{questionId}/edit")
    public String editQuestion(@PathVariable Long questionId, Model model) {
        var question = questions.require(questionId);
        var optionList = options.findByQuestionIdOrderByPositionAsc(questionId);
        QuestionForm form = new QuestionForm();
        form.setPrompt(question.getPrompt());
        form.setMarks(question.getMarks());
        form.setPosition(question.getPosition());
        form.setOptions(optionList.stream().map(o -> o.getText()).toList());
        form.setCorrectPosition(optionList.stream().filter(o -> o.isCorrect()).findFirst()
                .map(o -> o.getPosition()).orElse(null));
        model.addAttribute("quiz", quizzes.require(question.getQuiz().getId()));
        model.addAttribute("question", question);
        model.addAttribute("form", form);
        model.addAttribute("editable", question.getQuiz().getStatus() == com.quizarena.model.QuizStatus.DRAFT);
        return "admin/question-edit";
    }

    @PostMapping("/quizzes/{id}/questions")
    public String addQuestion(@PathVariable Long id, @Valid @ModelAttribute("form") QuestionForm form,
                              BindingResult binding, Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            Quiz quiz = quizzes.require(id);
            model.addAttribute("quiz", quiz);
            model.addAttribute("questionViews", questions.forQuiz(id).stream()
                    .map(q -> new AdminQuestionView(q, options.findByQuestionIdOrderByPositionAsc(q.getId()))).toList());
            model.addAttribute("editable", quiz.getStatus() == com.quizarena.model.QuizStatus.DRAFT);
            return "admin/questions";
        }
        try {
            questions.add(id, form);
            redirect.addFlashAttribute("success", "Question added.");
        } catch (DomainException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/admin/quizzes/" + id + "/questions";
    }

    @PostMapping("/questions/{questionId}")
    public String updateQuestion(@PathVariable Long questionId, @Valid @ModelAttribute("form") QuestionForm form,
                                 BindingResult binding, Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            var question = questions.require(questionId);
            Quiz quiz = quizzes.require(question.getQuiz().getId());
            model.addAttribute("question", question);
            model.addAttribute("quiz", quiz);
            model.addAttribute("editable", quiz.getStatus() == com.quizarena.model.QuizStatus.DRAFT);
            return "admin/question-edit";
        }
        try {
            Long quizId = questions.update(questionId, form).getQuiz().getId();
            redirect.addFlashAttribute("success", "Question updated.");
            return "redirect:/admin/quizzes/" + quizId + "/questions";
        } catch (DomainException exception) {
            Long quizId = questions.require(questionId).getQuiz().getId();
            redirect.addFlashAttribute("error", exception.getMessage());
            return "redirect:/admin/quizzes/" + quizId + "/questions";
        }
    }

    @PostMapping("/questions/{questionId}/delete")
    public String deleteQuestion(@PathVariable Long questionId, RedirectAttributes redirect) {
        try {
            Long quizId = questions.delete(questionId);
            redirect.addFlashAttribute("success", "Question deleted.");
            return "redirect:/admin/quizzes/" + quizId + "/questions";
        } catch (DomainException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
            return "redirect:/admin/quizzes";
        }
    }

    @GetMapping("/results")
    public String results(@RequestParam(required = false) String search,
                          @RequestParam(required = false) AttemptStatus status,
                          @RequestParam(required = false) Long quizId, Model model) {
        model.addAttribute("attempts", reports.searchResults(search, status, quizId));
        model.addAttribute("averageScore", reports.averageScore(search, quizId));
        model.addAttribute("search", search == null ? "" : search);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedQuizId", quizId);
        model.addAttribute("statuses", AttemptStatus.values());
        model.addAttribute("quizzes", quizzes.all());
        return "admin/results";
    }

    @GetMapping("/attempts/{id}")
    public String attemptResult(@PathVariable Long id, Model model) {
        var attempt = attemptService.adminResult(id);
        model.addAttribute("result", attemptService.resultView(attempt));
        model.addAttribute("isAdmin", true);
        return "result/detail";
    }

    @GetMapping("/participants")
    public String participants(@RequestParam(required = false) String search, Model model) {
        model.addAttribute("participants", userService.searchParticipants(search));
        model.addAttribute("search", search == null ? "" : search);
        return "admin/participants";
    }

    @PostMapping("/participants/{id}/status")
    public String updateParticipantStatus(@PathVariable Long id, @RequestParam boolean enabled,
                                          RedirectAttributes redirect) {
        try {
            userService.setParticipantEnabled(id, enabled);
            redirect.addFlashAttribute("success", enabled ? "Participant account enabled." : "Participant account disabled.");
        } catch (DomainException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/admin/participants";
    }

    private String action(Long id, RedirectAttributes redirect, Runnable operation, String message) {
        try {
            operation.run();
            redirect.addFlashAttribute("success", message);
        } catch (DomainException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/admin/quizzes";
    }
}
