package com.example.lms.academic.liveclass.entity;

import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.academic.liveclass.enums.LiveClassProvider;
import com.example.lms.academic.liveclass.enums.LiveClassRecordingStatus;
import com.example.lms.academic.liveclass.enums.LiveClassStatus;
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
import jakarta.persistence.UniqueConstraint;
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
        name = "live_class_sessions",
        indexes = {
                @Index(name = "idx_live_class_sessions_institute_status_start", columnList = "institute_id, status, scheduled_start_at"),
                @Index(name = "idx_live_class_sessions_batch", columnList = "batch_id")
        },
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_live_class_sessions_room_name", columnNames = "room_name")
        }
)
public class LiveClassSession extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "institute_id", nullable = false, foreignKey = @ForeignKey(name = "fk_live_class_sessions_institute"))
    private Institute institute;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false, foreignKey = @ForeignKey(name = "fk_live_class_sessions_course"))
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id", nullable = false, foreignKey = @ForeignKey(name = "fk_live_class_sessions_batch"))
    private Batch batch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "host_teacher_id", nullable = false, foreignKey = @ForeignKey(name = "fk_live_class_sessions_host_teacher"))
    private User hostTeacher;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_admin_id", nullable = false, foreignKey = @ForeignKey(name = "fk_live_class_sessions_created_by_admin"))
    private User createdByAdmin;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LiveClassProvider provider;

    @Column(name = "jitsi_domain", nullable = false, length = 255)
    private String jitsiDomain;

    @Column(name = "room_name", nullable = false, length = 255)
    private String roomName;

    @Column(name = "scheduled_start_at", nullable = false)
    private Instant scheduledStartAt;

    @Column(name = "scheduled_end_at", nullable = false)
    private Instant scheduledEndAt;

    @Column(name = "actual_start_at")
    private Instant actualStartAt;

    @Column(name = "actual_end_at")
    private Instant actualEndAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LiveClassStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "recording_status", nullable = false, length = 20)
    private LiveClassRecordingStatus recordingStatus;

    @Column(name = "recording_processing_started_at")
    private Instant recordingProcessingStartedAt;

    @Column(name = "recording_estimated_available_at")
    private Instant recordingEstimatedAvailableAt;

    @Column(name = "recording_progress_percent")
    private Integer recordingProgressPercent;

    @Column(name = "recording_status_message", length = 500)
    private String recordingStatusMessage;

    @Column(name = "recording_failure_reason", length = 1000)
    private String recordingFailureReason;

    @Column(name = "auto_record_enabled", nullable = false)
    private boolean autoRecordEnabled;

    @Column(name = "attendance_required", nullable = false)
    private boolean attendanceRequired;
}
