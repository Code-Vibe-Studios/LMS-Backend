package com.example.lms.academic.assessment.entity;

import com.example.lms.academic.assessment.enums.EmailNotificationStatus;
import com.example.lms.academic.assessment.enums.EmailNotificationType;
import com.example.lms.common.entity.BaseEntity;
import com.example.lms.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(
        name = "assessment_email_notifications",
        indexes = {
                @Index(
                        name = "idx_assessment_email_notifications_assessment_type_status",
                        columnList = "assessment_id,notification_type,status"),
                @Index(name = "idx_assessment_email_notifications_recipient", columnList = "recipient_user_id"),
                @Index(name = "idx_assessment_email_notifications_attempt", columnList = "attempt_id")
        }
)
public class AssessmentEmailNotification extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "assessment_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_assessment_email_notifications_assessment"))
    private Assessment assessment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "attempt_id",
            foreignKey = @ForeignKey(name = "fk_assessment_email_notifications_attempt"))
    private AssessmentAttempt attempt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "recipient_user_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_assessment_email_notifications_recipient"))
    private User recipientUser;

    @Column(name = "recipient_email", nullable = false, length = 150)
    private String recipientEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "notification_type", nullable = false, length = 60)
    private EmailNotificationType notificationType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EmailNotificationStatus status;

    @Column(nullable = false, length = 255)
    private String subject;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "queued_at", nullable = false)
    private Instant queuedAt;

    @Column(name = "sent_at")
    private Instant sentAt;
}
