package com.drivewise.service;

import com.drivewise.domain.Course;
import com.drivewise.domain.Role;
import com.drivewise.domain.User;
import com.drivewise.dto.CourseForm;
import com.drivewise.exception.BusinessException;
import com.drivewise.exception.NotFoundException;
import com.drivewise.repository.CourseRepository;
import com.drivewise.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CourseService {

    private final CourseRepository courses;
    private final UserRepository users;

    public CourseService(CourseRepository courses, UserRepository users) {
        this.courses = courses;
        this.users = users;
    }

    public List<Course> listAll() {
        return courses.findAllByOrderByName();
    }

    public List<Course> listActive() {
        return courses.findByActiveTrueOrderByName();
    }

    public Course get(Long id) {
        return courses.findById(id).orElseThrow(() -> new NotFoundException("Course not found"));
    }

    @Transactional
    public Course create(CourseForm form) {
        Course course = new Course(form.getName().trim(), form.getDescription(), form.getLicenseCategory(),
                form.getDurationDays(), form.getPracticalSessions(), form.getFee());
        applyInstructors(course, form.getInstructorIds());
        return courses.save(course);
    }

    @Transactional
    public Course update(Long id, CourseForm form) {
        Course course = get(id);
        course.setName(form.getName().trim());
        course.setDescription(form.getDescription());
        course.setLicenseCategory(form.getLicenseCategory());
        course.setDurationDays(form.getDurationDays());
        course.setPracticalSessions(form.getPracticalSessions());
        course.setFee(form.getFee());
        applyInstructors(course, form.getInstructorIds());
        return course;
    }

    @Transactional
    public void setActive(Long id, boolean active) {
        get(id).setActive(active);
    }

    private void applyInstructors(Course course, List<Long> ids) {
        List<User> chosen = users.findAllById(ids);
        if (chosen.stream().anyMatch(u -> u.getRole() != Role.INSTRUCTOR)) {
            throw new BusinessException("Only instructors can be assigned to a course.");
        }
        course.getInstructors().clear();
        course.getInstructors().addAll(chosen);
    }
}
