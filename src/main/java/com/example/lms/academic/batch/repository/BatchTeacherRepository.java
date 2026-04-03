package com.example.lms.academic.batch.repository;

import com.example.lms.academic.batch.entity.BatchTeacher;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BatchTeacherRepository extends JpaRepository<BatchTeacher, Long> {

    @Modifying
    void deleteByBatch_Id(Long batchId);

    @Query("""
            select bt.batch.id, count(bt.id)
            from BatchTeacher bt
            where bt.batch.id in :batchIds
            group by bt.batch.id
            """)
    List<Object[]> countByBatchIds(@Param("batchIds") Collection<Long> batchIds);
}
