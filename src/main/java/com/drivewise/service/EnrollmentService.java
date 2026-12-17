package com.drivewise.service;

import com.drivewise.domain.Course;
import com.drivewise.domain.Enrollment;
import com.drivewise.domain.EnrollmentStatus;
import com.drivewise.domain.Role;
import com.drivewise.domain.User;
import com.drivewise.exception.BusinessException;
import com.drivewise.exception.NotFoundException;
import com.drivewise.repository.EnrollmentRepository;
import com.drivewise.repository.PracticalSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class EnrollmentService {

    private final EnrollmentRepository enrollments;
    private final PracticalSessionRepository sessions;
    private final CourseService courses;
    private final UserService users;
    private final Clock clock;

    public EnrollmentService(EnrollmentRepository enrollments, PracticalSessionRepository sessions,
                             CourseService courses, UserService users, Clock clock) {
        this.enrollments = enrollments;
        this.sessions = sessions;
        this.courses = courses;
        this.users = users;
        this.clock = clock;
    }

    /**
     * Enrols a student in an active course. If the course has exactly one instructor, that instructor is assigned
     * straight away; otherwise the administrator assigns one.
     */
    @Transactional
    public Enrollment enroll(Long studentId, Long courseId) {
        User student = users.get(studentId);
        if (student.getRole() != Role.STUDENT) {
            throw new BusinessException("Only students can be enrolled in a course.");
        }
        Course course = courses.get(courseId);
        if (!course.isActive()) {
            throw new BusinessException("This course is not open for enrolment.");
        }
        if (enrollments.existsByStudentIdAndCourseIdAndStatus(studentId, courseId, EnrollmentStatus.ACTIVE)) {
            throw new BusinessException(student.getFullName() + " is already enrolled in " + course.getName() + ".");
        }
        Enrollment enrollment = new Enrollment(student, course, LocalDateTime.now(clock));
        if (course.getInstructors().size() == 1) {
            enrollment.setInstructor(course.getInstructors().iterator().next());
        }
        return enrollments.save(enrollment);
    }

    @Transactional
    public void assignInstructor(Long enrollmentId, Long instructorId) {
        Enrollment enrollment = get(enrollmentId);
        if (instructorId == null) {
            enrollment.setInstructor(null);
            return;
        }
        User instructor = users.get(instructorId);
        if (instructor.getRole() != Role.INSTRUCTOR) {
            throw new BusinessException("Please choose an instructor.");
        }
        if (!enrollment.getCourse().isTaughtBy(instructor)) {
            throw new BusinessException(instructor.getFullName() + " does not teach " + enrollment.getCourse().getName()
                    + ". Assign them to the course first.");
        }
        enrollment.setInstructor(instructor);
    }

    @Transactional
    public void changeStatus(Long enrollmentId, EnrollmentStatus status) {
        Enrollment enrollment = get(enrollmentId);
        if (!enrollment.isActive()) {
            throw new BusinessException("Only active enrolments can be changed.");
        }
        switch (status) {
            case COMPLETED -> enrollment.complete(LocalDateTime.now(clock));
            case CANCELLED -> enrollment.cancel();
            default -> throw new BusinessException("Unsupported status");
        }
    }

    public Enrollment get(Long id) {
        return enrollments.findDetailedById(id).orElseThrow(() -> new NotFoundException("Enrolment not found"));
    }

    public List<Enrollment> forStudent(Long studentId) {
        return enrollments.findForStudent(studentId);
    }

    public List<Enrollment> all(EnrollmentStatus status) {
        return enrollments.findAllDetailed(status);
    }

    /** Active enrolments of one instructor, or of everyone when instructorId is null. */
    public List<Enrollment> active(Long instructorId) {
        return enrollments.findActive(instructorId);
    }

    /** Completed practical sessions per enrolment id. */
    public Map<Long, Long> completedSessions(Collection<Enrollment> list) {
        Map<Long, Long> result = new HashMap<>();
        if (list.isEmpty()) {
            return result;
        }
        for (Object[] row : sessions.completedCounts(list.stream().map(Enrollment::getId).toList())) {
            result.put((Long) row[0], (Long) row[1]);
        }
        return result;
    }
}
