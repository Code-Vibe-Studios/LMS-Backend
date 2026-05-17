package com.example.lms.academic.assessment.repository;

import com.example.lms.academic.assessment.entity.AssessmentQuestion;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssessmentQuestionRepository extends JpaRepository<AssessmentQuestion, Long> {

    @EntityGraph(attributePaths = {"assessment", "options"})
    List<AssessmentQuestion> findAllByAssessment_IdOrderBySortOrderAscIdAsc(Long assessmentId);

    @EntityGraph(attributePaths = {"assessment", "options"})
    Optional<AssessmentQuestion> findByIdAndAssessment_Id(Long id, Long assessmentId);

    @EntityGraph(attributePaths = {"assessment", "options"})
    List<AssessmentQuestion> findAllByAssessment_IdAndIdIn(Long assessmentId, Collection<Long> ids);

    long countByAssessment_Id(Long assessmentId);

    boolean existsByAssessment_IdAndSortOrder(Long assessmentId, Integer sortOrder);

    boolean existsByAssessment_IdAndSortOrderAndIdNot(Long assessmentId, Integer sortOrder, Long id);

    @Query("""
            select coalesce(sum(q.marks), 0)
            from AssessmentQuestion q
            where q.assessment.id = :assessmentId
            """)
    BigDecimal sumMarksByAssessmentId(@Param("assessmentId") Long assessmentId);

    @Query("""
            select q.assessment.id, count(q.id)
            from AssessmentQuestion q
            where q.assessment.id in :assessmentIds
            group by q.assessment.id
            """)
    List<Object[]> countByAssessmentIds(@Param("assessmentIds") Collection<Long> assessmentIds);
}
