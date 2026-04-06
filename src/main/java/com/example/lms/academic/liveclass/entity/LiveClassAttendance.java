package com.example.lms.academic.liveclass.entity;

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
        name = "live_class_attendance",
        indexes = {
                @Index(name = "idx_live_class_attendance_session_student", columnList = "session_id, student_id")
        },
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_live_class_attendance_session_student", columnNames = {"session_id", "student_id"})
        }
)
public class LiveClassAttendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false, foreignKey = @ForeignKey(name = "fk_live_class_attendance_session"))
    private LiveClassSession session;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false, foreignKey = @ForeignKey(name = "fk_live_class_attendance_student"))
    private User student;

    @Column(name = "first_join_at")
    private Instant firstJoinAt;

    @Column(name = "last_leave_at")
    private Instant lastLeaveAt;

    @Column(name = "total_minutes", nullable = false)
    private long totalMinutes;

    @Column(name = "present_flag", nullable = false)
    private boolean presentFlag;

    @Column(name = "join_count", nullable = false)
    private int joinCount;
}
