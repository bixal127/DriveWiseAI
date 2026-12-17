package com.drivewise.web;

import com.drivewise.domain.EnrollmentStatus;
import com.drivewise.domain.LicenseCategory;
import com.drivewise.domain.Role;
import com.drivewise.dto.CourseForm;
import com.drivewise.dto.UserForm;
import com.drivewise.exception.BusinessException;
import com.drivewise.rag.DocumentService;
import com.drivewise.rag.EvaluationService;
import com.drivewise.security.AppUserDetails;
import com.drivewise.service.CourseService;
import com.drivewise.service.EnrollmentService;
import com.drivewise.service.UserService;
import jakarta.validation.Valid;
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

/** Administrator pages: users, courses, enrolments and the AI retrieval evaluation. */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UserService users;
    private final CourseService courses;
    private final EnrollmentService enrollments;
    private final EvaluationService evaluation;
    private final DocumentService documents;

    public AdminController(UserService users, CourseService courses, EnrollmentService enrollments,
                           EvaluationService evaluation, DocumentService documents) {
        this.users = users;
        this.courses = courses;
        this.enrollments = enrollments;
        this.evaluation = evaluation;
        this.documents = documents;
    }

    // ---------- Users ----------

    @GetMapping("/users")
    public String users(Model model) {
        model.addAttribute("users", users.listAll());
        return "admin/users";
    }

    @GetMapping("/users/new")
    public String newUser(Model model) {
        model.addAttribute("form", new UserForm());
        model.addAttribute("roles", Role.values());
        return "admin/user-form";
    }

    @PostMapping("/users/new")
    public String createUser(@Valid @ModelAttribute("form") UserForm form, BindingResult result, Model model,
                             RedirectAttributes redirect) {
        model.addAttribute("roles", Role.values());
        if (result.hasErrors()) {
            return "admin/user-form";
        }
        try {
            users.create(form, form.getRole());
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return "admin/user-form";
        }
        redirect.addFlashAttribute("success", form.getRole().getLabel() + " account created for " + form.getFullName() + ".");
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/enabled")
    public String setEnabled(@PathVariable Long id, @RequestParam boolean enabled,
                             @AuthenticationPrincipal AppUserDetails me, RedirectAttributes redirect) {
        users.setEnabled(id, enabled, me.getId());
        redirect.addFlashAttribute("success", enabled ? "Account enabled." : "Account disabled.");
        return "redirect:/admin/users";
    }

    // ---------- Courses ----------

    @GetMapping("/courses")
    public String courses(Model model) {
        model.addAttribute("courses", courses.listAll());
        return "admin/courses";
    }

    @GetMapping("/courses/new")
    public String newCourse(Model model) {
        model.addAttribute("form", new CourseForm());
        return courseForm(model, null);
    }

    @PostMapping("/courses/new")
    public String createCourse(@Valid @ModelAttribute("form") CourseForm form, BindingResult result, Model model,
                               RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return courseForm(model, null);
        }
        courses.create(form);
        redirect.addFlashAttribute("success", "Course created.");
        return "redirect:/admin/courses";
    }

    @GetMapping("/courses/{id}/edit")
    public String editCourse(@PathVariable Long id, Model model) {
        model.addAttribute("form", CourseForm.from(courses.get(id)));
        return courseForm(model, id);
    }

    @PostMapping("/courses/{id}/edit")
    public String updateCourse(@PathVariable Long id, @Valid @ModelAttribute("form") CourseForm form,
                               BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return courseForm(model, id);
        }
        courses.update(id, form);
        redirect.addFlashAttribute("success", "Course updated.");
        return "redirect:/admin/courses";
    }

    @PostMapping("/courses/{id}/active")
    public String setCourseActive(@PathVariable Long id, @RequestParam boolean active, RedirectAttributes redirect) {
        courses.setActive(id, active);
        redirect.addFlashAttribute("success", active ? "Course reopened for enrolment." : "Course closed for enrolment.");
        return "redirect:/admin/courses";
    }

    private String courseForm(Model model, Long id) {
        model.addAttribute("courseId", id);
        model.addAttribute("categories", LicenseCategory.values());
        model.addAttribute("instructors", users.instructors());
        return "admin/course-form";
    }

    // ---------- Enrolments ----------

    @GetMapping("/enrollments")
    public String enrollments(@RequestParam(required = false) EnrollmentStatus status, Model model) {
        var list = enrollments.all(status);
        model.addAttribute("enrollments", list);
        model.addAttribute("completed", enrollments.completedSessions(list));
        model.addAttribute("status", status);
        model.addAttribute("statuses", EnrollmentStatus.values());
        model.addAttribute("students", users.students());
        model.addAttribute("courses", courses.listActive());
        return "admin/enrollments";
    }

    @PostMapping("/enrollments")
    public String enroll(@RequestParam Long studentId, @RequestParam Long courseId, RedirectAttributes redirect) {
        var e = enrollments.enroll(studentId, courseId);
        redirect.addFlashAttribute("success", e.getStudent().getFullName() + " enrolled in " + e.getCourse().getName() + ".");
        return "redirect:/admin/enrollments";
    }

    @PostMapping("/enrollments/{id}/instructor")
    public String assign(@PathVariable Long id, @RequestParam(required = false) Long instructorId,
                         RedirectAttributes redirect) {
        enrollments.assignInstructor(id, instructorId);
        redirect.addFlashAttribute("success", "Instructor updated.");
        return "redirect:/admin/enrollments";
    }

    @PostMapping("/enrollments/{id}/status")
    public String changeStatus(@PathVariable Long id, @RequestParam EnrollmentStatus status, RedirectAttributes redirect) {
        enrollments.changeStatus(id, status);
        redirect.addFlashAttribute("success", "Enrolment marked as " + status.getLabel().toLowerCase() + ".");
        return "redirect:/admin/enrollments";
    }

    // ---------- AI evaluation ----------

    @GetMapping("/evaluation")
    public String evaluation(Model model) {
        return evaluationPage(model);
    }

    @PostMapping("/evaluation/run")
    public String runEvaluation(Model model) {
        model.addAttribute("report", evaluation.run());
        return evaluationPage(model);
    }

    @PostMapping("/evaluation/cases")
    public String addCase(@RequestParam String question, @RequestParam(required = false) Long documentId,
                          @RequestParam(required = false) Integer page, RedirectAttributes redirect) {
        evaluation.addCase(question, documentId, page);
        redirect.addFlashAttribute("success", "Test question added.");
        return "redirect:/admin/evaluation";
    }

    @PostMapping("/evaluation/cases/{id}/delete")
    public String deleteCase(@PathVariable Long id, RedirectAttributes redirect) {
        evaluation.deleteCase(id);
        redirect.addFlashAttribute("success", "Test question removed.");
        return "redirect:/admin/evaluation";
    }

    private String evaluationPage(Model model) {
        model.addAttribute("cases", evaluation.listCases());
        model.addAttribute("documents", documents.listReady());
        return "admin/evaluation";
    }
}
