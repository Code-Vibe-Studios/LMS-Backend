package com.example.lms.academic.batch.entity;

import com.example.lms.common.entity.BaseEntity;
import com.example.lms.user.entity.User;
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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "batch_students",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_batch_student", columnNames = {"batch_id", "student_id"})
        },
        indexes = {
                @Index(name = "idx_batch_students_batch_id", columnList = "batch_id"),
                @Index(name = "idx_batch_students_student_id", columnList = "student_id")
        }
)
public class BatchStudent extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id", nullable = false, foreignKey = @ForeignKey(name = "fk_batch_students_batch"))
    private Batch batch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false, foreignKey = @ForeignKey(name = "fk_batch_students_student"))
    private User student;
}
