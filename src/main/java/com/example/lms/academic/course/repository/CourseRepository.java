package com.example.lms.academic.course.repository;

import com.example.lms.academic.course.entity.Course;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseRepository extends JpaRepository<Course, Long> {

    @EntityGraph(attributePaths = "institute")
    Optional<Course> findByIdAndInstitute_Id(Long id, Long instituteId);

    @EntityGraph(attributePaths = "institute")
    List<Course> findAllByInstitute_IdOrderByCreatedAtDesc(Long instituteId);

    long countByInstitute_Id(Long instituteId);
}
