package com.example.lms.academic.assessment.entity;

import com.example.lms.academic.assessment.enums.AssessmentEvaluationStatus;
import com.example.lms.academic.assessment.enums.AssessmentResultStatus;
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
        name = "assessment_results",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_assessment_results_attempt_id", columnNames = {"attempt_id"})
        },
        indexes = {
                @Index(name = "idx_assessment_results_assessment_id", columnList = "assessment_id"),
                @Index(name = "idx_assessment_results_student_id", columnList = "student_id"),
                @Index(name = "idx_assessment_results_evaluation_status", columnList = "evaluation_status"),
                @Index(name = "idx_assessment_results_result_status", columnList = "result_status"),
                @Index(name = "idx_assessment_results_published_at", columnList = "published_at"),
                @Index(name = "idx_assessment_results_assessment_student", columnList = "assessment_id,student_id")
        }
)
public class AssessmentResult extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assessment_id", nullable = false, foreignKey = @ForeignKey(name = "fk_assessment_results_assessment"))
    private Assessment assessment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attempt_id", nullable = false, foreignKey = @ForeignKey(name = "fk_assessment_results_attempt"))
    private AssessmentAttempt attempt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false, foreignKey = @ForeignKey(name = "fk_assessment_results_student"))
    private User student;

    @Column(name = "total_marks", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalMarks;

    @Column(name = "obtained_marks", nullable = false, precision = 10, scale = 2)
    private BigDecimal obtainedMarks;

    @Column(nullable = false, precision = 7, scale = 2)
    private BigDecimal percentage;

    @Enumerated(EnumType.STRING)
    @Column(name = "result_status", nullable = false, length = 20)
    private AssessmentResultStatus resultStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "evaluation_status", nullable = false, length = 30)
    private AssessmentEvaluationStatus evaluationStatus;

    @Column(length = 20)
    private String grade;

    @Column(name = "passed")
    private Boolean passed;

    @Column(name = "published", nullable = false)
    private boolean published;

    @Column(name = "published_at")
    private Instant publishedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "evaluated_by", foreignKey = @ForeignKey(name = "fk_assessment_results_evaluated_by"))
    private User evaluatedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "published_by_user_id", foreignKey = @ForeignKey(name = "fk_assessment_results_published_by_user"))
    private User publishedByUser;

    @Column(name = "overall_feedback", columnDefinition = "TEXT")
    private String overallFeedback;
}
