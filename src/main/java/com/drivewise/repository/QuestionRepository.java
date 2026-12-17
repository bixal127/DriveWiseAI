package com.drivewise.repository;

import com.drivewise.domain.Question;
import com.drivewise.domain.Topic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    @Query("select q from Question q where (:topic is null or q.topic = :topic) order by q.topic, q.id")
    List<Question> search(@Param("topic") Topic topic);

    List<Question> findByActiveTrueOrderByTopicAscIdAsc();

    long countByActiveTrue();
}
