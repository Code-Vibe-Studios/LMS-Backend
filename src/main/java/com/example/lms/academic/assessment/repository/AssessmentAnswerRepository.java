package com.example.lms.academic.assessment.repository;

import com.example.lms.academic.assessment.entity.AssessmentAnswer;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssessmentAnswerRepository extends JpaRepository<AssessmentAnswer, Long> {

    @Query("""
            select distinct aa
            from AssessmentAnswer aa
            join fetch aa.question q
            left join fetch aa.selectedOptions sao
            left join fetch sao.option
            where aa.attempt.id = :attemptId
            order by q.sortOrder asc, aa.id asc
            """)
    List<AssessmentAnswer> findDetailedByAttemptId(@Param("attemptId") Long attemptId);

    List<AssessmentAnswer> findAllByAttempt_Id(Long attemptId);

    Optional<AssessmentAnswer> findByAttempt_IdAndQuestion_Id(Long attemptId, Long questionId);

    List<AssessmentAnswer> findAllByAttempt_IdAndIdIn(Long attemptId, Collection<Long> ids);
}
