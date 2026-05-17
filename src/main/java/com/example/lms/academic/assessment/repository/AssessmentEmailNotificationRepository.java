package com.example.lms.academic.assessment.repository;

import com.example.lms.academic.assessment.entity.AssessmentEmailNotification;
import com.example.lms.academic.assessment.enums.EmailNotificationStatus;
import com.example.lms.academic.assessment.enums.EmailNotificationType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssessmentEmailNotificationRepository extends JpaRepository<AssessmentEmailNotification, Long> {

    @EntityGraph(attributePaths = {"assessment", "attempt", "recipientUser"})
    List<AssessmentEmailNotification> findAllByAssessment_IdOrderByQueuedAtDescIdDesc(Long assessmentId);

    @EntityGraph(attributePaths = {"assessment", "attempt", "recipientUser"})
    List<AssessmentEmailNotification> findAllByIdIn(Collection<Long> ids);

    @Query("""
            select count(aen.id) > 0
            from AssessmentEmailNotification aen
            where aen.assessment.id = :assessmentId
              and aen.recipientUser.id = :recipientUserId
              and aen.notificationType = :notificationType
              and aen.status in :statuses
              and (:attemptId is null or (aen.attempt is not null and aen.attempt.id = :attemptId))
            """)
    boolean existsByRecipientAndTypeAndStatus(
            @Param("assessmentId") Long assessmentId,
            @Param("attemptId") Long attemptId,
            @Param("recipientUserId") Long recipientUserId,
            @Param("notificationType") EmailNotificationType notificationType,
            @Param("statuses") Collection<EmailNotificationStatus> statuses);

    @Query("""
            select distinct aen.assessment.id
            from AssessmentEmailNotification aen
            where aen.notificationType = :notificationType
              and aen.status = :status
              and aen.queuedAt >= :fromTime
            """)
    List<Long> findAssessmentIdsWithNotificationSince(
            @Param("notificationType") EmailNotificationType notificationType,
            @Param("status") EmailNotificationStatus status,
            @Param("fromTime") Instant fromTime);
}
