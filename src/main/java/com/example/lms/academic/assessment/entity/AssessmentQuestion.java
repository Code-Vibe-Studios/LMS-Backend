package com.example.lms.academic.assessment.entity;

import com.example.lms.academic.assessment.enums.AssessmentQuestionType;
import com.example.lms.common.entity.BaseEntity;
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
        name = "assessment_questions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_assessment_questions_assessment_sort_order",
                        columnNames = {"assessment_id", "sort_order"})
        },
        indexes = {
                @Index(name = "idx_assessment_questions_assessment_id", columnList = "assessment_id"),
                @Index(name = "idx_assessment_questions_question_type", columnList = "question_type")
        }
)
public class AssessmentQuestion extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assessment_id", nullable = false, foreignKey = @ForeignKey(name = "fk_assessment_questions_assessment"))
    private Assessment assessment;

    @Column(name = "question_text", nullable = false, columnDefinition = "TEXT")
    private String questionText;

    @Enumerated(EnumType.STRING)
    @Column(name = "question_type", nullable = false, length = 30)
    private AssessmentQuestionType questionType;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal marks;

    @Builder.Default
    @Column(name = "negative_marks", nullable = false, precision = 10, scale = 2)
    private BigDecimal negativeMarks = BigDecimal.ZERO;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    @Builder.Default
    @Column(name = "required_flag", nullable = false)
    private boolean requiredFlag = true;

    @Column(name = "answer_key_text", columnDefinition = "TEXT")
    private String answerKeyText;

    @Column(columnDefinition = "TEXT")
    private String explanation;

    @Builder.Default
    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder asc, id asc")
    private List<AssessmentOption> options = new ArrayList<>();

    public void replaceOptions(List<AssessmentOption> newOptions) {
        options.clear();
        if (newOptions == null) {
            return;
        }
        newOptions.forEach(this::addOption);
    }

    public void addOption(AssessmentOption option) {
        option.setQuestion(this);
        options.add(option);
    }
}
