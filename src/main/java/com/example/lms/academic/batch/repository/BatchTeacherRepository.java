package com.example.lms.academic.batch.repository;

import com.example.lms.academic.batch.entity.BatchTeacher;
import com.example.lms.user.entity.User;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BatchTeacherRepository extends JpaRepository<BatchTeacher, Long> {

    @Modifying
    void deleteByBatch_Id(Long batchId);

    boolean existsByBatch_IdAndTeacher_Id(Long batchId, Long teacherId);

    boolean existsByBatch_IdAndBatch_Institute_IdAndTeacher_Id(Long batchId, Long instituteId, Long teacherId);

    Optional<BatchTeacher> findByBatch_IdAndTeacher_Id(Long batchId, Long teacherId);

    @Query("""
            select bt
            from BatchTeacher bt
            join fetch bt.teacher t
            where bt.batch.id = :batchId
            order by t.firstName asc, t.lastName asc, t.id asc
            """)
    List<BatchTeacher> findAllByBatchId(@Param("batchId") Long batchId);

    @Query("""
            select bt.teacher.id
            from BatchTeacher bt
            where bt.batch.id = :batchId and bt.teacher.id in :teacherIds
            """)
    List<Long> findAssignedTeacherIds(
            @Param("batchId") Long batchId,
            @Param("teacherIds") Collection<Long> teacherIds);

    @Query("""
            select t
            from BatchTeacher bt
            join bt.teacher t
            left join fetch t.institute
            where bt.batch.id = :batchId
              and bt.batch.institute.id = :instituteId
            order by t.firstName asc, t.lastName asc, t.id asc
            """)
    List<User> findTeachersByBatchIdAndInstituteId(
            @Param("batchId") Long batchId,
            @Param("instituteId") Long instituteId);

    @Query("""
            select bt.batch.id, count(bt.id)
            from BatchTeacher bt
            where bt.batch.id in :batchIds
            group by bt.batch.id
            """)
    List<Object[]> countByBatchIds(@Param("batchIds") Collection<Long> batchIds);
}
