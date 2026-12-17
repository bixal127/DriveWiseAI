package com.drivewise.repository;

import com.drivewise.domain.AssistantQuery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AssistantQueryRepository extends JpaRepository<AssistantQuery, Long> {

    List<AssistantQuery> findTop15ByUserIdOrderByCreatedAtDesc(Long userId);

    @Query("select q from AssistantQuery q join fetch q.user order by q.createdAt desc limit 8")
    List<AssistantQuery> findRecent();

    long countByFoundFalse();

    @Query("select avg(q.responseMs) from AssistantQuery q")
    Double averageResponseMs();
}
