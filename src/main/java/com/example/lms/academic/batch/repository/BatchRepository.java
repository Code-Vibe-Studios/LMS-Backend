package com.example.lms.academic.batch.repository;

import com.example.lms.academic.batch.entity.Batch;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BatchRepository extends JpaRepository<Batch, Long> {

    @EntityGraph(attributePaths = {"course", "institute"})
    Optional<Batch> findByIdAndInstitute_Id(Long id, Long instituteId);

    @EntityGraph(attributePaths = {"course", "institute"})
    List<Batch> findAllByInstitute_IdOrderByCreatedAtDesc(Long instituteId);

    @Query("""
            select distinct b
            from BatchTeacher bt
            join bt.batch b
            join fetch b.course
            join fetch b.institute
            where bt.teacher.id = :teacherId and b.institute.id = :instituteId
            order by b.createdAt desc
            """)
    List<Batch> findAssignedToTeacher(@Param("teacherId") Long teacherId, @Param("instituteId") Long instituteId);

    @Query("""
            select distinct b
            from BatchStudent bs
            join bs.batch b
            join fetch b.course
            join fetch b.institute
            where bs.student.id = :studentId and b.institute.id = :instituteId
            order by b.createdAt desc
            """)
    List<Batch> findAssignedToStudent(@Param("studentId") Long studentId, @Param("instituteId") Long instituteId);

    long countByInstitute_Id(Long instituteId);
}
