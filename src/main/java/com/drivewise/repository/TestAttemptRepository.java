package com.drivewise.repository;

import com.drivewise.domain.AttemptStatus;
import com.drivewise.domain.TestAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TestAttemptRepository extends JpaRepository<TestAttempt, Long> {

    Optional<TestAttempt> findFirstByStudentIdAndTestIdAndStatus(Long studentId, Long testId, AttemptStatus status);

    boolean existsByTestId(Long testId);

    long countByStatus(AttemptStatus status);

    @Query("select a from TestAttempt a join fetch a.test join fetch a.student where a.id = :id")
    Optional<TestAttempt> findDetailedById(@Param("id") Long id);

    @Query("""
            select a from TestAttempt a join fetch a.test
            where a.student.id = :studentId and a.status = com.drivewise.domain.AttemptStatus.SUBMITTED
            order by a.submittedAt desc""")
    List<TestAttempt> findSubmittedForStudent(@Param("studentId") Long studentId);

    @Query("""
            select a from TestAttempt a join fetch a.test join fetch a.student
            where a.status = com.drivewise.domain.AttemptStatus.SUBMITTED
            order by a.submittedAt desc""")
    List<TestAttempt> findAllSubmitted();

    /** Per test: testId, attempts, average percentage, passes. */
    @Query("""
            select a.test.id, count(a), avg(a.percentage), sum(case when a.passed = true then 1 else 0 end)
            from TestAttempt a where a.status = com.drivewise.domain.AttemptStatus.SUBMITTED
            group by a.test.id""")
    List<Object[]> statsByTest();

    /** Per test for one student: testId, best percentage, attempts. */
    @Query("""
            select a.test.id, max(a.percentage), count(a) from TestAttempt a
            where a.student.id = :studentId and a.status = com.drivewise.domain.AttemptStatus.SUBMITTED
            group by a.test.id""")
    List<Object[]> bestByTestForStudent(@Param("studentId") Long studentId);

    @Query("""
            select count(a), sum(case when a.passed = true then 1 else 0 end), avg(a.percentage)
            from TestAttempt a where a.status = com.drivewise.domain.AttemptStatus.SUBMITTED""")
    List<Object[]> overallStats();
}
