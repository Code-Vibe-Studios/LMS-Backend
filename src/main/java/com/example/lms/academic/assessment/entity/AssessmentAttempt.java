package com.example.lms.academic.assessment.entity;

import com.example.lms.academic.assessment.enums.AssessmentAttemptStatus;
import com.example.lms.academic.batch.entity.Batch;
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
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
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
        name = "assessment_attempts",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_assessment_attempts_assessment_student_attempt",
                        columnNames = {"assessment_id", "student_id", "attempt_number"})
        },
        indexes = {
                @Index(name = "idx_assessment_attempts_assessment_id", columnList = "assessment_id"),
                @Index(name = "idx_assessment_attempts_student_id", columnList = "student_id"),
                @Index(name = "idx_assessment_attempts_batch_id", columnList = "batch_id"),
                @Index(name = "idx_assessment_attempts_status", columnList = "status"),
                @Index(name = "idx_assessment_attempts_assessment_student", columnList = "assessment_id,student_id"),
                @Index(name = "idx_assessment_attempts_assessment_status", columnList = "assessment_id,status")
        }
)
public class AssessmentAttempt extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assessment_id", nullable = false, foreignKey = @ForeignKey(name = "fk_assessment_attempts_assessment"))
    private Assessment assessment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false, foreignKey = @ForeignKey(name = "fk_assessment_attempts_student"))
    private User student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id", nullable = false, foreignKey = @ForeignKey(name = "fk_assessment_attempts_batch"))
    private Batch batch;

    @Column(name = "attempt_number", nullable = false)
    private Integer attemptNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AssessmentAttemptStatus status;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "auto_submitted", nullable = false)
    private boolean autoSubmitted;

    @Column(name = "time_spent_seconds", nullable = false)
    private Long timeSpentSeconds;

    @Column(precision = 10, scale = 2)
    private BigDecimal score;

    @Column(precision = 7, scale = 2)
    private BigDecimal percentage;

    private Boolean passed;

    @Column(name = "time_taken_seconds")
    private Long timeTakenSeconds;
}
