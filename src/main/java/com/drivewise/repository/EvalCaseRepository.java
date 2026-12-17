package com.drivewise.repository;

import com.drivewise.domain.EvalCase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface EvalCaseRepository extends JpaRepository<EvalCase, Long> {

    @Query("select c from EvalCase c left join fetch c.expectedDocument order by c.id")
    List<EvalCase> findAllDetailed();
}
