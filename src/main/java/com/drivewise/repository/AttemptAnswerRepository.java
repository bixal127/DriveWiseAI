package com.drivewise.repository;

import com.drivewise.domain.AttemptAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AttemptAnswerRepository extends JpaRepository<AttemptAnswer, Long> {

    @Query("select a from AttemptAnswer a join fetch a.question where a.attempt.id = :attemptId")
    List<AttemptAnswer> findForAttempt(@Param("attemptId") Long attemptId);

    /** Topic, correct answers, answers: across all submitted attempts, or one student's when studentId is set. */
    @Query("""
            select q.topic, sum(case when a.correct = true then 1 else 0 end), count(a)
            from AttemptAnswer a join a.question q join a.attempt t
            where t.status = com.drivewise.domain.AttemptStatus.SUBMITTED
              and (:studentId is null or t.student.id = :studentId)
            group by q.topic""")
    List<Object[]> topicStats(@Param("studentId") Long studentId);
}
