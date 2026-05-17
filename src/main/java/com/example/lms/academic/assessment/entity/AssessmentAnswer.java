package com.example.lms.academic.assessment.entity;

import com.example.lms.academic.assessment.enums.AssessmentAnswerCorrectnessStatus;
import com.example.lms.common.entity.BaseEntity;
import com.example.lms.user.entity.User;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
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
        name = "assessment_answers",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_assessment_answers_attempt_question", columnNames = {"attempt_id", "question_id"})
        },
        indexes = {
                @Index(name = "idx_assessment_answers_attempt_id", columnList = "attempt_id"),
                @Index(name = "idx_assessment_answers_question_id", columnList = "question_id"),
                @Index(name = "idx_assessment_answers_correctness_status", columnList = "correctness_status")
        }
)
public class AssessmentAnswer extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attempt_id", nullable = false, foreignKey = @ForeignKey(name = "fk_assessment_answers_attempt"))
    private AssessmentAttempt attempt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false, foreignKey = @ForeignKey(name = "fk_assessment_answers_question"))
    private AssessmentQuestion question;

    @Column(name = "answer_text", columnDefinition = "TEXT")
    private String answerText;

    @Column(name = "subjective_answer_text", columnDefinition = "TEXT")
    private String subjectiveAnswerText;

    @Column(name = "awarded_marks", precision = 10, scale = 2)
    private BigDecimal awardedMarks;

    @Enumerated(EnumType.STRING)
    @Column(name = "correctness_status", nullable = false, length = 20)
    private AssessmentAnswerCorrectnessStatus correctnessStatus;

    @Column(name = "evaluator_feedback", columnDefinition = "TEXT")
    private String evaluatorFeedback;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "evaluated_by_user_id", foreignKey = @ForeignKey(name = "fk_assessment_answers_evaluated_by_user"))
    private User evaluatedByUser;

    @Column(name = "evaluated_at")
    private Instant evaluatedAt;

    @Builder.Default
    @OneToMany(mappedBy = "answer", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id asc")
    private List<AssessmentAnswerOption> selectedOptions = new ArrayList<>();

    public void replaceSelectedOptions(List<AssessmentAnswerOption> newSelectedOptions) {
        selectedOptions.clear();
        if (newSelectedOptions == null) {
            return;
        }
        newSelectedOptions.forEach(this::addSelectedOption);
    }

    public void addSelectedOption(AssessmentAnswerOption selectedOption) {
        selectedOption.setAnswer(this);
        selectedOptions.add(selectedOption);
    }
}
