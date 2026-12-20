package com.drivewise.web;

import com.drivewise.domain.Enrollment;
import com.drivewise.domain.PracticalSession;
import com.drivewise.domain.SessionStatus;
import com.drivewise.domain.TestAttempt;
import com.drivewise.rag.AssistantService;
import com.drivewise.rag.DocumentService;
import com.drivewise.repository.QuestionRepository;
import com.drivewise.security.AppUserDetails;
import com.drivewise.service.AttemptService;
import com.drivewise.service.DashboardService;
import com.drivewise.service.EnrollmentService;
import com.drivewise.service.MockTestService;
import com.drivewise.service.PracticalSessionService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** A dashboard for each role. */
@Controller
public class HomeController {

    private final EnrollmentService enrollments;
    private final PracticalSessionService sessions;
    private final AttemptService attempts;
    private final MockTestService tests;
    private final DocumentService documents;
    private final QuestionRepository questions;
    private final DashboardService dashboard;
    private final AssistantService assistant;
    private final Clock clock;

    public HomeController(EnrollmentService enrollments, PracticalSessionService sessions, AttemptService attempts,
                          MockTestService tests, DocumentService documents, QuestionRepository questions,
                          DashboardService dashboard, AssistantService assistant, Clock clock) {
        this.enrollments = enrollments;
        this.sessions = sessions;
        this.attempts = attempts;
        this.tests = tests;
        this.documents = documents;
        this.questions = questions;
        this.dashboard = dashboard;
        this.assistant = assistant;
        this.clock = clock;
    }

    @GetMapping("/home")
    public String home(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("now", LocalDateTime.now(clock));
        model.addAttribute("llmEnabled", assistant.isLlmEnabled());
        return switch (me.getRole()) {
            case STUDENT -> student(me, model);
            case INSTRUCTOR -> instructor(me, model);
            case ADMIN -> admin(model);
        };
    }

    private String student(AppUserDetails me, Model model) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Enrollment> mine = enrollments.forStudent(me.getId());
        List<PracticalSession> lessons = sessions.forStudent(me.getId());
        List<TestAttempt> results = attempts.submittedForStudent(me.getId());
        model.addAttribute("enrollments", mine);
        model.addAttribute("completed", enrollments.completedSessions(mine));
        model.addAttribute("upcoming", lessons.stream()
                .filter(s -> s.getStatus() == SessionStatus.SCHEDULED && s.getEndTime().isAfter(now)).limit(3).toList());
        model.addAttribute("results", results.stream().limit(4).toList());
        model.addAttribute("topics", attempts.studentTopicStats(me.getId()));
        model.addAttribute("testCount", tests.listPublished().size());
        model.addAttribute("documentCount", documents.listReady().size());
        model.addAttribute("attemptCount", results.size());
        model.addAttribute("askedAssistant", !assistant.history(me.getId()).isEmpty());
        return "dashboard/student";
    }

    private String instructor(AppUserDetails me, Model model) {
        List<Enrollment> students = enrollments.active(me.getId());
        model.addAttribute("students", students);
        model.addAttribute("completed", enrollments.completedSessions(students));
        model.addAttribute("upcoming", sessions.upcoming(me.getId()).stream().limit(6).toList());
        model.addAttribute("results", attempts.allSubmitted().stream().limit(6).toList());
        model.addAttribute("topics", attempts.classTopicStats());
        model.addAttribute("questionCount", questions.countByActiveTrue());
        model.addAttribute("documentCount", documents.listReady().size());
        model.addAttribute("testCount", tests.listAll().size());
        return "dashboard/instructor";
    }

    private String admin(Model model) {
        model.addAttribute("stats", dashboard.adminStats());
        model.addAttribute("recentQuestions", dashboard.recentQuestions());
        model.addAttribute("unassigned", enrollments.active(null).stream().filter(e -> e.getInstructor() == null).toList());
        return "dashboard/admin";
    }
}
