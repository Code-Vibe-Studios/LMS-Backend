package com.example.lms.academic.liveclass.entity;

import com.example.lms.academic.liveclass.enums.LiveClassRecordingStatus;
import com.example.lms.common.entity.BaseEntity;
import com.example.lms.storage.enums.StorageProviderType;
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
import jakarta.persistence.OneToOne;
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
        name = "live_class_recordings",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_live_class_recordings_session", columnNames = "session_id")
        },
        indexes = {
                @Index(name = "idx_live_class_recordings_student_visibility", columnList = "institute_id, batch_id, processing_status, visible_to_students"),
                @Index(name = "idx_live_class_recordings_live_class_id", columnList = "live_class_id"),
                @Index(name = "idx_live_class_recordings_available_at", columnList = "available_at")
        }
)
public class LiveClassRecording extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false, foreignKey = @ForeignKey(name = "fk_live_class_recordings_session"))
    private LiveClassSession session;

    @Column(name = "live_class_id")
    private Long liveClassId;

    @Column(name = "institute_id")
    private Long instituteId;

    @Column(name = "course_id")
    private Long courseId;

    @Column(name = "batch_id")
    private Long batchId;

    @Column(name = "teacher_id")
    private Long teacherId;

    @Column(name = "external_session_id", length = 255)
    private String externalSessionId;

    @Column(name = "room_name", length = 255)
    private String roomName;

    @Enumerated(EnumType.STRING)
    @Column(name = "storage_provider", length = 20)
    private StorageProviderType storageProvider;

    @Column(name = "bucket_name", length = 100)
    private String bucketName;

    @Column(name = "object_key", length = 1000)
    private String objectKey;

    @Column(name = "metadata_object_key", length = 1000)
    private String metadataObjectKey;

    @Column(name = "recording_url", length = 1000)
    private String recordingUrl;

    @Column(name = "original_file_name", length = 255)
    private String originalFileName;

    @Column(name = "mime_type", length = 255)
    private String mimeType;

    @Column(name = "size_bytes")
    private Long sizeBytes;

    @Column(name = "duration_seconds")
    private Long durationSeconds;

    @Column(length = 255)
    private String checksum;

    @Column(name = "recording_started_at")
    private Instant recordingStartedAt;

    @Column(name = "recording_ended_at")
    private Instant recordingEndedAt;

    @Column(name = "available_at")
    private Instant availableAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "processing_status", nullable = false, length = 20)
    private LiveClassRecordingStatus processingStatus;

    @Column(name = "failure_reason", length = 1000)
    private String failureReason;

    @Column(name = "visible_to_students", nullable = false)
    private boolean visibleToStudents;
}
