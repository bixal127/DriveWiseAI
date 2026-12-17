package com.drivewise.repository;

import com.drivewise.domain.Enrollment;
import com.drivewise.domain.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    boolean existsByStudentIdAndCourseIdAndStatus(Long studentId, Long courseId, EnrollmentStatus status);

    long countByStatus(EnrollmentStatus status);

    @Query("""
            select e from Enrollment e join fetch e.student join fetch e.course left join fetch e.instructor
            where e.id = :id""")
    Optional<Enrollment> findDetailedById(@Param("id") Long id);

    @Query("""
            select e from Enrollment e join fetch e.course left join fetch e.instructor
            where e.student.id = :studentId order by e.enrolledAt desc""")
    List<Enrollment> findForStudent(@Param("studentId") Long studentId);

    @Query("""
            select e from Enrollment e join fetch e.student join fetch e.course left join fetch e.instructor
            where (:status is null or e.status = :status) order by e.enrolledAt desc""")
    List<Enrollment> findAllDetailed(@Param("status") EnrollmentStatus status);

    @Query("""
            select e from Enrollment e join fetch e.student join fetch e.course left join fetch e.instructor
            where e.status = com.drivewise.domain.EnrollmentStatus.ACTIVE
              and (:instructorId is null or e.instructor.id = :instructorId)
            order by e.student.fullName""")
    List<Enrollment> findActive(@Param("instructorId") Long instructorId);

    @Query("""
            select e.course.name, count(e) from Enrollment e
            where e.status <> com.drivewise.domain.EnrollmentStatus.CANCELLED
            group by e.course.name order by e.course.name""")
    List<Object[]> countByCourse();
}
