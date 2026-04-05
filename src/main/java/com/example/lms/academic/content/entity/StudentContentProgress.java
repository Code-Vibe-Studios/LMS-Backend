package com.example.lms.academic.content.entity;

import com.example.lms.common.entity.BaseEntity;
import com.example.lms.institute.entity.Institute;
import com.example.lms.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
        name = "student_content_progress",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_student_content_progress", columnNames = {"student_id", "content_id"})
        },
        indexes = {
                @Index(name = "idx_student_content_progress_student_id", columnList = "student_id"),
                @Index(name = "idx_student_content_progress_content_id", columnList = "content_id")
        }
)
public class StudentContentProgress extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "institute_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_student_content_progress_institute"))
    private Institute institute;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "student_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_student_content_progress_student"))
    private User student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "content_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_student_content_progress_content"))
    private CourseContent content;

    @Column(name = "progress_percent", nullable = false)
    private Integer progressPercent;

    @Column(nullable = false)
    private boolean completed;

    @Column(name = "last_accessed_at", nullable = false)
    private Instant lastAccessedAt;
}
