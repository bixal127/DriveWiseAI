package com.drivewise.service;

import com.drivewise.domain.Enrollment;
import com.drivewise.domain.PracticalSession;
import com.drivewise.domain.SessionStatus;
import com.drivewise.domain.User;
import com.drivewise.dto.SessionForm;
import com.drivewise.exception.BusinessException;
import com.drivewise.exception.ForbiddenException;
import com.drivewise.exception.NotFoundException;
import com.drivewise.repository.PracticalSessionRepository;
import com.drivewise.security.AppUserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** Scheduling practical driving sessions, with clash detection, attendance and instructor remarks. */
@Service
public class PracticalSessionService {

    private final PracticalSessionRepository sessions;
    private final EnrollmentService enrollments;
    private final Clock clock;

    public PracticalSessionService(PracticalSessionRepository sessions, EnrollmentService enrollments, Clock clock) {
        this.sessions = sessions;
        this.enrollments = enrollments;
        this.clock = clock;
    }

    @Transactional
    public PracticalSession schedule(SessionForm form, AppUserDetails actor) {
        Enrollment enrollment = enrollments.get(form.getEnrollmentId());
        if (!enrollment.isActive()) {
            throw new BusinessException("Sessions can only be scheduled for active enrolments.");
        }
        User instructor = enrollment.getInstructor();
        if (instructor == null) {
            throw new BusinessException("Assign an instructor to " + enrollment.getStudent().getFullName()
                    + "'s enrolment first.");
        }
        if (!actor.isAdmin() && !instructor.getId().equals(actor.getId())) {
            throw new ForbiddenException("You can only schedule sessions for your own students.");
        }

        LocalDateTime start = form.getStartTime();
        LocalDateTime end = start.plusMinutes(form.getDurationMinutes());
        if (!start.isAfter(LocalDateTime.now(clock))) {
            throw new BusinessException("Please choose a time in the future.");
        }
        if (sessions.countInstructorClashes(instructor.getId(), start, end, SessionStatus.BOOKED) > 0) {
            throw new BusinessException(instructor.getFullName() + " already has a session at that time.");
        }
        if (sessions.countStudentClashes(enrollment.getStudent().getId(), start, end, SessionStatus.BOOKED) > 0) {
            throw new BusinessException(enrollment.getStudent().getFullName() + " already has a session at that time.");
        }
        return sessions.save(new PracticalSession(enrollment, instructor, start, end, clean(form.getVehicle()),
                clean(form.getLocation()), LocalDateTime.now(clock)));
    }

    /** Records attendance once the session has started. A present student gets a score from 0 to 10. */
    @Transactional
    public void recordResult(Long id, boolean present, Integer score, String remarks, AppUserDetails actor) {
        PracticalSession session = getOwned(id, actor);
        if (session.getStatus() == SessionStatus.CANCELLED) {
            throw new BusinessException("This session was cancelled.");
        }
        if (!session.hasStarted(LocalDateTime.now(clock))) {
            throw new BusinessException("You can record attendance once the session has started.");
        }
        if (present && (score == null || score < 0 || score > 10)) {
            throw new BusinessException("Please give a score from 0 to 10.");
        }
        String note = clean(remarks);
        if (note != null && note.length() > 1000) {
            note = note.substring(0, 1000);
        }
        session.recordAttendance(present, score, note);
    }

    @Transactional
    public void cancel(Long id, AppUserDetails actor) {
        PracticalSession session = getOwned(id, actor);
        if (session.getStatus() != SessionStatus.SCHEDULED) {
            throw new BusinessException("Only scheduled sessions can be cancelled.");
        }
        if (session.hasStarted(LocalDateTime.now(clock))) {
            throw new BusinessException("This session has already started.");
        }
        session.cancel();
    }

    private PracticalSession getOwned(Long id, AppUserDetails actor) {
        PracticalSession session = sessions.findDetailedById(id)
                .orElseThrow(() -> new NotFoundException("Session not found"));
        if (!actor.isAdmin() && !session.getInstructor().getId().equals(actor.getId())) {
            throw new ForbiddenException("This session belongs to another instructor.");
        }
        return session;
    }

    /** All sessions for administrators, own sessions for instructors. */
    public List<PracticalSession> forStaff(AppUserDetails actor) {
        return sessions.findForInstructor(actor.isAdmin() ? null : actor.getId());
    }

    public List<PracticalSession> forStudent(Long studentId) {
        return sessions.findForStudent(studentId);
    }

    public List<PracticalSession> upcoming(Long instructorId) {
        return sessions.findUpcoming(instructorId, LocalDateTime.now(clock));
    }

    private static String clean(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }
}
