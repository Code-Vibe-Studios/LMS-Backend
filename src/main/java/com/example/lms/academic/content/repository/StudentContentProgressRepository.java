package com.example.lms.academic.content.repository;

import com.example.lms.academic.content.entity.StudentContentProgress;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentContentProgressRepository extends JpaRepository<StudentContentProgress, Long> {

    Optional<StudentContentProgress> findByStudent_IdAndContent_Id(Long studentId, Long contentId);

    List<StudentContentProgress> findAllByStudent_IdAndContent_IdIn(Long studentId, Collection<Long> contentIds);

    Optional<StudentContentProgress> findByStudent_IdAndContent_IdAndInstitute_Id(Long studentId, Long contentId, Long instituteId);

    List<StudentContentProgress> findAllByStudent_IdAndContent_IdInAndInstitute_Id(
            Long studentId,
            Collection<Long> contentIds,
            Long instituteId);
}
