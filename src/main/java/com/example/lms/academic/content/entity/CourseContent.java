package com.example.lms.academic.content.entity;

import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.content.enums.CourseContentStatus;
import com.example.lms.academic.content.enums.CourseContentType;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.common.entity.BaseEntity;
import com.example.lms.institute.entity.Institute;
import com.example.lms.storage.enums.StorageProviderType;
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
        name = "course_contents",
        indexes = {
                @Index(name = "idx_course_contents_institute_id", columnList = "institute_id"),
                @Index(name = "idx_course_contents_course_id", columnList = "course_id"),
                @Index(name = "idx_course_contents_batch_id", columnList = "batch_id"),
                @Index(name = "idx_course_contents_status", columnList = "status"),
                @Index(name = "idx_course_contents_content_type", columnList = "content_type"),
                @Index(name = "idx_course_contents_uploaded_by_user_id", columnList = "uploaded_by_user_id"),
                @Index(name = "idx_course_contents_deleted", columnList = "deleted"),
                @Index(name = "idx_course_contents_batch_order", columnList = "batch_id, order_index")
        }
)
public class CourseContent extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "institute_id", nullable = false, foreignKey = @ForeignKey(name = "fk_course_contents_institute"))
    private Institute institute;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false, foreignKey = @ForeignKey(name = "fk_course_contents_course"))
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id", nullable = false, foreignKey = @ForeignKey(name = "fk_course_contents_batch"))
    private Batch batch;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "content_type", nullable = false, length = 20)
    private CourseContentType contentType;

    @Column(name = "file_name", length = 255)
    private String fileName;

    @Column(name = "original_file_name", length = 255)
    private String originalFileName;

    @Column(name = "content_type_mime", length = 255)
    private String contentTypeMime;

    @Column(name = "file_size")
    private Long fileSize;

    @Enumerated(EnumType.STRING)
    @Column(name = "storage_provider", length = 20)
    private StorageProviderType storageProvider;

    @Column(name = "storage_bucket", length = 100)
    private String storageBucket;

    @Column(name = "object_key", length = 1000)
    private String objectKey;

    @Column(name = "public_url", length = 1000)
    private String publicUrl;

    @Column(name = "external_url", length = 1000)
    private String externalUrl;

    @Column(name = "duration_seconds")
    private Long durationSeconds;

    @Column(name = "thumbnail_url", length = 1000)
    private String thumbnailUrl;

    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CourseContentStatus status;

    @Column(name = "upload_completed", nullable = false)
    private boolean uploadCompleted;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by_user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_course_contents_uploaded_by"))
    private User uploadedByUser;

    @Column(nullable = false)
    private boolean deleted;
}
