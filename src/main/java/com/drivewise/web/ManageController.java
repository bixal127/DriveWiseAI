package com.drivewise.web;

import com.drivewise.domain.MockTest;
import com.drivewise.domain.Question;
import com.drivewise.domain.Topic;
import com.drivewise.dto.MockTestForm;
import com.drivewise.dto.QuestionForm;
import com.drivewise.dto.SessionForm;
import com.drivewise.exception.BusinessException;
import com.drivewise.security.AppUserDetails;
import com.drivewise.service.AttemptService;
import com.drivewise.service.EnrollmentService;
import com.drivewise.service.MockTestService;
import com.drivewise.service.PracticalSessionService;
import com.drivewise.service.QuestionService;
import com.drivewise.service.ReportService;
import com.drivewise.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Instructor (and admin) tools: question bank, mock tests, results and practical lessons. */
@Controller
@RequestMapping("/manage")
public class ManageController {

    private final QuestionService questions;
    private final MockTestService tests;
    private final AttemptService attempts;
    private final PracticalSessionService sessions;
    private final EnrollmentService enrollments;
    private final ReportService reports;
    private final UserService users;
    private final java.time.Clock clock;

    public ManageController(QuestionService questions, MockTestService tests, AttemptService attempts,
                            PracticalSessionService sessions, EnrollmentService enrollments, ReportService reports,
                            UserService users, java.time.Clock clock) {
        this.clock = clock;
        this.questions = questions;
        this.tests = tests;
        this.attempts = attempts;
        this.sessions = sessions;
        this.enrollments = enrollments;
        this.reports = reports;
        this.users = users;
    }

    // ---------- Question bank ----------

    @GetMapping("/questions")
    public String questions(@RequestParam(required = false) Topic topic, Model model) {
        model.addAttribute("questions", questions.search(topic));
        model.addAttribute("topic", topic);
        model.addAttribute("topics", Topic.values());
        return "manage/questions";
    }

    @GetMapping("/questions/new")
    public String newQuestion(Model model) {
        model.addAttribute("form", new QuestionForm());
        return questionForm(model, null);
    }

    @PostMapping("/questions/new")
    public String createQuestion(@Valid @ModelAttribute("form") QuestionForm form, BindingResult result, Model model,
                                 @AuthenticationPrincipal AppUserDetails me, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return questionForm(model, null);
        }
        questions.create(form, users.get(me.getId()));
        redirect.addFlashAttribute("success", "Question added to the bank.");
        return "redirect:/manage/questions";
    }

    @GetMapping("/questions/{id}/edit")
    public String editQuestion(@PathVariable Long id, Model model) {
        model.addAttribute("form", QuestionForm.from(questions.get(id)));
        return questionForm(model, id);
    }

    @PostMapping("/questions/{id}/edit")
    public String updateQuestion(@PathVariable Long id, @Valid @ModelAttribute("form") QuestionForm form,
                                 BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return questionForm(model, id);
        }
        questions.update(id, form);
        redirect.addFlashAttribute("success", "Question updated.");
        return "redirect:/manage/questions";
    }

    @PostMapping("/questions/{id}/active")
    public String toggleQuestion(@PathVariable Long id, @RequestParam boolean active, RedirectAttributes redirect) {
        questions.setActive(id, active);
        redirect.addFlashAttribute("success", active ? "Question restored." : "Question hidden from new tests.");
        return "redirect:/manage/questions";
    }

    private String questionForm(Model model, Long id) {
        model.addAttribute("questionId", id);
        model.addAttribute("topics", Topic.values());
        return "manage/question-form";
    }

    // ---------- Mock tests ----------

    @GetMapping("/tests")
    public String tests(Model model) {
        model.addAttribute("tests", tests.listAll());
        model.addAttribute("counts", tests.questionCounts());
        model.addAttribute("stats", attempts.statsByTest());
        return "manage/tests";
    }

    @GetMapping("/tests/new")
    public String newTest(Model model) {
        model.addAttribute("form", new MockTestForm());
        return testForm(model, null);
    }

    @PostMapping("/tests/new")
    public String createTest(@Valid @ModelAttribute("form") MockTestForm form, BindingResult result, Model model,
                             @AuthenticationPrincipal AppUserDetails me, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return testForm(model, null);
        }
        MockTest test = tests.create(form, users.get(me.getId()));
        redirect.addFlashAttribute("success", "\"" + test.getTitle() + "\" saved with " + test.getQuestions().size()
                + " questions. Publish it when it's ready for students.");
        return "redirect:/manage/tests";
    }

    @GetMapping("/tests/{id}/edit")
    public String editTest(@PathVariable Long id, Model model) {
        model.addAttribute("form", MockTestForm.from(tests.get(id)));
        return testForm(model, id);
    }

    @PostMapping("/tests/{id}/edit")
    public String updateTest(@PathVariable Long id, @Valid @ModelAttribute("form") MockTestForm form,
                             BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return testForm(model, id);
        }
        try {
            tests.update(id, form);
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return testForm(model, id);
        }
        redirect.addFlashAttribute("success", "Test updated.");
        return "redirect:/manage/tests";
    }

    @PostMapping("/tests/{id}/publish")
    public String publish(@PathVariable Long id, @RequestParam boolean published, RedirectAttributes redirect) {
        tests.setPublished(id, published);
        redirect.addFlashAttribute("success", published ? "Test published. Students can take it now." : "Test unpublished.");
        return "redirect:/manage/tests";
    }

    private String testForm(Model model, Long id) {
        Map<Topic, List<Question>> byTopic = new LinkedHashMap<>();
        for (Question q : questions.active()) {
            byTopic.computeIfAbsent(q.getTopic(), t -> new java.util.ArrayList<>()).add(q);
        }
        model.addAttribute("questionsByTopic", byTopic);
        model.addAttribute("testId", id);
        model.addAttribute("locked", id != null && tests.hasAttempts(id));
        return "manage/test-form";
    }

    // ---------- Results ----------

    @GetMapping("/results")
    public String results(Model model) {
        model.addAttribute("attempts", attempts.allSubmitted());
        model.addAttribute("tests", tests.listAll());
        model.addAttribute("stats", attempts.statsByTest());
        model.addAttribute("topics", attempts.classTopicStats());
        return "manage/results";
    }

    @GetMapping("/results.csv")
    public ResponseEntity<byte[]> resultsCsv() {
        byte[] body = reports.resultsCsv(attempts.allSubmitted()).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"mock-test-results.csv\"")
                .body(body);
    }

    // ---------- Practical lessons ----------

    @GetMapping("/lessons")
    public String lessons(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("sessions", sessions.forStaff(me));
        model.addAttribute("now", java.time.LocalDateTime.now(clock));
        return "manage/lessons";
    }

    @GetMapping("/lessons/new")
    public String newLesson(@AuthenticationPrincipal AppUserDetails me, @RequestParam(required = false) Long enrollment,
                            Model model) {
        SessionForm form = new SessionForm();
        form.setEnrollmentId(enrollment);
        model.addAttribute("form", form);
        return lessonForm(me, model);
    }

    @PostMapping("/lessons/new")
    public String createLesson(@Valid @ModelAttribute("form") SessionForm form, BindingResult result,
                               @AuthenticationPrincipal AppUserDetails me, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return lessonForm(me, model);
        }
        try {
            var session = sessions.schedule(form, me);
            redirect.addFlashAttribute("success", "Lesson scheduled for " + session.getEnrollment().getStudent().getFullName() + ".");
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return lessonForm(me, model);
        }
        return "redirect:/manage/lessons";
    }

    @PostMapping("/lessons/{id}/result")
    public String recordLesson(@PathVariable Long id, @RequestParam boolean present,
                               @RequestParam(required = false) Integer score,
                               @RequestParam(required = false) String remarks,
                               @AuthenticationPrincipal AppUserDetails me, RedirectAttributes redirect) {
        sessions.recordResult(id, present, score, remarks, me);
        redirect.addFlashAttribute("success", present ? "Attendance and score saved." : "Marked as absent.");
        return "redirect:/manage/lessons";
    }

    @PostMapping("/lessons/{id}/cancel")
    public String cancelLesson(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails me,
                               RedirectAttributes redirect) {
        sessions.cancel(id, me);
        redirect.addFlashAttribute("success", "Lesson cancelled.");
        return "redirect:/manage/lessons";
    }

    private String lessonForm(AppUserDetails me, Model model) {
        model.addAttribute("enrollments", enrollments.active(me.isAdmin() ? null : me.getId()).stream()
                .filter(e -> e.getInstructor() != null).toList());
        return "manage/lesson-form";
    }
}
