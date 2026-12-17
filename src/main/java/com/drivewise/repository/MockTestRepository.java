package com.drivewise.repository;

import com.drivewise.domain.MockTest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MockTestRepository extends JpaRepository<MockTest, Long> {

    @Query("select distinct t from MockTest t left join fetch t.questions where t.id = :id")
    Optional<MockTest> findWithQuestionsById(@Param("id") Long id);

    @Query("select t from MockTest t order by t.createdAt desc")
    List<MockTest> findAllNewestFirst();

    List<MockTest> findByPublishedTrueOrderByTitle();

    /** Question count per test: testId, count. */
    @Query("select t.id, size(t.questions) from MockTest t")
    List<Object[]> questionCounts();
}
