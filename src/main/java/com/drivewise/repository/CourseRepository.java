package com.drivewise.repository;

import com.drivewise.domain.Course;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseRepository extends JpaRepository<Course, Long> {

    List<Course> findByActiveTrueOrderByName();

    List<Course> findAllByOrderByName();
}
