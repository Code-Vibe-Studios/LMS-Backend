package com.example.lms.academic.assessment.entity;

import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.academic.assessment.enums.AssessmentType;
import com.example.lms.academic.assessment.enums.ResultPublishMode;
import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.common.entity.BaseEntity;
import com.example.lms.institute.entity.Institute;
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
        name = "assessments",
        indexes = {
                @Index(name = "idx_assessments_institute_id", columnList = "institute_id"),
                @Index(name = "idx_assessments_batch_id", columnList = "batch_id"),
                @Index(name = "idx_assessments_course_id", columnList = "course_id"),
                @Index(name = "idx_assessments_created_by_user_id", columnList = "created_by_user_id"),
                @Index(name = "idx_assessments_status", columnList = "status"),
                @Index(name = "idx_assessments_institute_status_start_at", columnList = "institute_id,status,start_at"),
                @Index(name = "idx_assessments_start_end_at", columnList = "start_at,end_at"),
                @Index(name = "idx_assessments_institute_batch_status", columnList = "institute_id,batch_id,status"),
                @Index(name = "idx_assessments_institute_course_status", columnList = "institute_id,course_id,status")
        }
)
public class Assessment extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "institute_id", nullable = false, foreignKey = @ForeignKey(name = "fk_assessments_institute"))
    private Institute institute;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false, foreignKey = @ForeignKey(name = "fk_assessments_course"))
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id", nullable = false, foreignKey = @ForeignKey(name = "fk_assessments_batch"))
    private Batch batch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_assessments_created_by_user"))
    private User createdByUser;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(columnDefinition = "TEXT")
    private String instructions;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AssessmentType type;

    @Column(name = "total_marks", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalMarks;

    @Column(name = "pass_marks", nullable = false, precision = 10, scale = 2)
    private BigDecimal passMarks;

    @Column(name = "duration_minutes", nullable = false)
    private Integer durationMinutes;

    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Column(name = "end_at", nullable = false)
    private Instant endAt;

    @Column(name = "max_attempts", nullable = false)
    private Integer maxAttempts;

    @Column(name = "allow_late_submission", nullable = false)
    private boolean allowLateSubmission;

    @Column(name = "shuffle_questions", nullable = false)
    private boolean shuffleQuestions;

    @Column(name = "shuffle_options", nullable = false)
    private boolean shuffleOptions;

    @Enumerated(EnumType.STRING)
    @Column(name = "result_publish_mode", nullable = false, length = 30)
    private ResultPublishMode resultPublishMode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AssessmentStatus status;
}
