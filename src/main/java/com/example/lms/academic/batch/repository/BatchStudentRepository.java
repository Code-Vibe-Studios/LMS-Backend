package com.example.lms.academic.batch.repository;

import com.example.lms.academic.batch.entity.BatchStudent;
import com.example.lms.user.entity.User;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BatchStudentRepository extends JpaRepository<BatchStudent, Long> {

    @Modifying
    void deleteByBatch_Id(Long batchId);

    boolean existsByBatch_IdAndStudent_Id(Long batchId, Long studentId);

    boolean existsByBatch_IdAndBatch_Institute_IdAndStudent_Id(Long batchId, Long instituteId, Long studentId);

    Optional<BatchStudent> findByBatch_IdAndStudent_Id(Long batchId, Long studentId);

    @Query("""
            select bs
            from BatchStudent bs
            join fetch bs.student s
            where bs.batch.id = :batchId
            order by s.firstName asc, s.lastName asc, s.id asc
            """)
    List<BatchStudent> findAllByBatchId(@Param("batchId") Long batchId);

    @Query("""
            select bs.student.id
            from BatchStudent bs
            where bs.batch.id = :batchId and bs.student.id in :studentIds
            """)
    List<Long> findAssignedStudentIds(
            @Param("batchId") Long batchId,
            @Param("studentIds") Collection<Long> studentIds);

    @Query("""
            select s
            from BatchStudent bs
            join bs.student s
            left join fetch s.institute
            where bs.batch.id = :batchId
              and bs.batch.institute.id = :instituteId
            order by s.firstName asc, s.lastName asc, s.id asc
            """)
    List<User> findStudentsByBatchIdAndInstituteId(
            @Param("batchId") Long batchId,
            @Param("instituteId") Long instituteId);

    @Query("""
            select bs.batch.id
            from BatchStudent bs
            where bs.student.id = :studentId
              and bs.batch.institute.id = :instituteId
            """)
    List<Long> findAssignedBatchIds(
            @Param("studentId") Long studentId,
            @Param("instituteId") Long instituteId);

    @Query("""
            select bs.batch.id, count(bs.id)
            from BatchStudent bs
            where bs.batch.id in :batchIds
            group by bs.batch.id
            """)
    List<Object[]> countByBatchIds(@Param("batchIds") Collection<Long> batchIds);
}
