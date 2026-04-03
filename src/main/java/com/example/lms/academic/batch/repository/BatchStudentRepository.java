package com.example.lms.academic.batch.repository;

import com.example.lms.academic.batch.entity.BatchStudent;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BatchStudentRepository extends JpaRepository<BatchStudent, Long> {

    @Modifying
    void deleteByBatch_Id(Long batchId);

    @Query("""
            select bs.batch.id, count(bs.id)
            from BatchStudent bs
            where bs.batch.id in :batchIds
            group by bs.batch.id
            """)
    List<Object[]> countByBatchIds(@Param("batchIds") Collection<Long> batchIds);
}
