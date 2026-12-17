package com.drivewise.repository;

import com.drivewise.domain.PracticalSession;
import com.drivewise.domain.SessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PracticalSessionRepository extends JpaRepository<PracticalSession, Long> {

    @Query("""
            select s from PracticalSession s join fetch s.enrollment e join fetch e.student join fetch e.course
            join fetch s.instructor where s.id = :id""")
    Optional<PracticalSession> findDetailedById(@Param("id") Long id);

    /** Sessions of one instructor (or everyone's when instructorId is null), newest first. */
    @Query("""
            select s from PracticalSession s join fetch s.enrollment e join fetch e.student join fetch e.course
            join fetch s.instructor
            where (:instructorId is null or s.instructor.id = :instructorId)
            order by s.startTime desc""")
    List<PracticalSession> findForInstructor(@Param("instructorId") Long instructorId);

    @Query("""
            select s from PracticalSession s join fetch s.enrollment e join fetch e.course join fetch s.instructor
            where e.student.id = :studentId order by s.startTime""")
    List<PracticalSession> findForStudent(@Param("studentId") Long studentId);

    @Query("""
            select s from PracticalSession s join fetch s.enrollment e join fetch e.student join fetch e.course
            where s.status = com.drivewise.domain.SessionStatus.SCHEDULED and s.startTime >= :from
              and (:instructorId is null or s.instructor.id = :instructorId)
            order by s.startTime""")
    List<PracticalSession> findUpcoming(@Param("instructorId") Long instructorId, @Param("from") LocalDateTime from);

    /** Overlapping booked sessions of an instructor: start < otherEnd and end > otherStart. */
    @Query("""
            select count(s) from PracticalSession s
            where s.instructor.id = :instructorId and s.status in :statuses
              and s.startTime < :end and s.endTime > :start""")
    long countInstructorClashes(@Param("instructorId") Long instructorId, @Param("start") LocalDateTime start,
                                @Param("end") LocalDateTime end, @Param("statuses") Collection<SessionStatus> statuses);

    @Query("""
            select count(s) from PracticalSession s
            where s.enrollment.student.id = :studentId and s.status in :statuses
              and s.startTime < :end and s.endTime > :start""")
    long countStudentClashes(@Param("studentId") Long studentId, @Param("start") LocalDateTime start,
                             @Param("end") LocalDateTime end, @Param("statuses") Collection<SessionStatus> statuses);

    /** Completed sessions per enrollment: enrollmentId, count. */
    @Query("""
            select s.enrollment.id, count(s) from PracticalSession s
            where s.status = com.drivewise.domain.SessionStatus.COMPLETED and s.enrollment.id in :ids
            group by s.enrollment.id""")
    List<Object[]> completedCounts(@Param("ids") Collection<Long> enrollmentIds);

    long countByStatus(SessionStatus status);
}
