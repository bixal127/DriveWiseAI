package com.drivewise.web;

import com.drivewise.domain.Enrollment;
import com.drivewise.domain.MockTest;
import com.drivewise.domain.TestAttempt;
import com.drivewise.dto.TopicScore;
import com.drivewise.security.AppUserDetails;
import com.drivewise.service.AttemptService;
import com.drivewise.service.EnrollmentService;
import com.drivewise.service.MockTestService;
import com.drivewise.service.PracticalSessionService;
import com.drivewise.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Student pages: mock tests, progress report and practical lessons. */
@Controller
public class StudentController {

    private final MockTestService tests;
    private final AttemptService attempts;
    private final EnrollmentService enrollments;
    private final PracticalSessionService sessions;
    private final UserService users;

    public StudentController(MockTestService tests, AttemptService attempts, EnrollmentService enrollments,
                             PracticalSessionService sessions, UserService users) {
        this.tests = tests;
        this.attempts = attempts;
        this.enrollments = enrollments;
        this.sessions = sessions;
        this.users = users;
    }

    @GetMapping("/tests")
    public String tests(@AuthenticationPrincipal AppUserDetails me, Model model) {
        List<MockTest> published = tests.listPublished();
        model.addAttribute("tests", published);
        model.addAttribute("counts", tests.questionCounts());
        model.addAttribute("best", attempts.bestByTest(me.getId()));
        model.addAttribute("history", attempts.submittedForStudent(me.getId()));
        return "tests/list";
    }

    @PostMapping("/tests/{id}/start")
    public String start(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails me) {
        TestAttempt attempt = attempts.start(id, users.get(me.getId()));
        return "redirect:/tests/attempts/" + attempt.getId();
    }

    @GetMapping("/tests/attempts/{id}")
    public String attempt(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails me, Model model) {
        TestAttempt attempt = attempts.openForStudent(id, me.getId());
        model.addAttribute("attempt", attempt);
        model.addAttribute("questions", attempt.getTest().getQuestions());
        if (!attempt.isSubmitted()) {
            model.addAttribute("secondsLeft", attempts.secondsLeft(attempt));
            return "tests/take";
        }
        var answers = attempts.answersByQuestion(attempt.getId());
        model.addAttribute("answers", answers);
        model.addAttribute("breakdown", AttemptService.topicBreakdown(answers.values()));
        model.addAttribute("unanswered", answers.values().stream().filter(a -> a.getSelectedOption() == null).count());
        return "tests/result";
    }

    @PostMapping("/tests/attempts/{id}/submit")
    public String submit(@PathVariable Long id, HttpServletRequest request, @AuthenticationPrincipal AppUserDetails me,
                         RedirectAttributes redirect) {
        // Answers arrive as q<questionId>=A..D
        Map<Long, String> selected = new HashMap<>();
        request.getParameterMap().forEach((name, values) -> {
            if (name.startsWith("q") && values.length > 0) {
                try {
                    selected.put(Long.parseLong(name.substring(1)), values[0]);
                } catch (NumberFormatException ignored) {
                    // not an answer field
                }
            }
        });
        TestAttempt attempt = attempts.submit(id, me.getId(), selected);
        redirect.addFlashAttribute(Boolean.TRUE.equals(attempt.getPassed()) ? "success" : "error",
                "You scored " + attempt.getScore() + " out of " + attempt.getTotal() + " ("
                        + attempt.getPercentage().stripTrailingZeros().toPlainString() + "%). "
                        + (Boolean.TRUE.equals(attempt.getPassed()) ? "Passed!" : "Keep practising."));
        return "redirect:/tests/attempts/" + id;
    }

    @GetMapping("/progress")
    public String progress(@AuthenticationPrincipal AppUserDetails me, Model model) {
        List<TopicScore> topics = attempts.studentTopicStats(me.getId());
        model.addAttribute("topics", topics);
        model.addAttribute("weakest", topics.stream().filter(t -> t.total() > 0)
                .min(Comparator.comparingInt(TopicScore::percent)).orElse(null));
        model.addAttribute("history", attempts.submittedForStudent(me.getId()));
        return "student/progress";
    }

    @GetMapping("/lessons")
    public String lessons(@AuthenticationPrincipal AppUserDetails me, Model model) {
        List<Enrollment> mine = enrollments.forStudent(me.getId());
        model.addAttribute("enrollments", mine);
        model.addAttribute("completed", enrollments.completedSessions(mine));
        model.addAttribute("sessions", sessions.forStudent(me.getId()));
        return "student/lessons";
    }
}
