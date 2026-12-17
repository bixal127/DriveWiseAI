package com.drivewise.web;

import com.drivewise.domain.Enrollment;
import com.drivewise.security.AppUserDetails;
import com.drivewise.service.CourseService;
import com.drivewise.service.EnrollmentService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Set;
import java.util.stream.Collectors;

@Controller
public class CourseController {

    private final CourseService courses;
    private final EnrollmentService enrollments;

    public CourseController(CourseService courses, EnrollmentService enrollments) {
        this.courses = courses;
        this.enrollments = enrollments;
    }

    @GetMapping("/courses")
    public String list(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("courses", courses.listActive());
        Set<Long> enrolled = me.isStudent()
                ? enrollments.forStudent(me.getId()).stream().filter(Enrollment::isActive)
                        .map(e -> e.getCourse().getId()).collect(Collectors.toSet())
                : Set.of();
        model.addAttribute("enrolledCourseIds", enrolled);
        return "courses/list";
    }

    @PostMapping("/courses/{id}/enroll")
    public String enroll(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails me, RedirectAttributes redirect) {
        Enrollment e = enrollments.enroll(me.getId(), id);
        redirect.addFlashAttribute("success", "You are enrolled in " + e.getCourse().getName() + "."
                + (e.getInstructor() == null ? " The centre will assign your instructor soon."
                : " Your instructor is " + e.getInstructor().getFullName() + "."));
        return "redirect:/home";
    }
}
