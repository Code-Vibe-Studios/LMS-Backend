package com.example.lms.academic.assessment.entity;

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
        name = "assessment_answer_options",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_assessment_answer_options_answer_option", columnNames = {"answer_id", "option_id"})
        },
        indexes = {
                @Index(name = "idx_assessment_answer_options_answer_id", columnList = "answer_id"),
                @Index(name = "idx_assessment_answer_options_option_id", columnList = "option_id")
        }
)
public class AssessmentAnswerOption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "answer_id", nullable = false, foreignKey = @ForeignKey(name = "fk_assessment_answer_options_answer"))
    private AssessmentAnswer answer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "option_id", nullable = false, foreignKey = @ForeignKey(name = "fk_assessment_answer_options_option"))
    private AssessmentOption option;
}
