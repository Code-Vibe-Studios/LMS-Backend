package com.example.lms.academic.assessment;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.lms.academic.assessment.entity.AssessmentAnswer;
import com.example.lms.academic.assessment.entity.AssessmentAnswerOption;
import com.example.lms.academic.assessment.entity.AssessmentAttempt;
import com.example.lms.academic.assessment.entity.AssessmentOption;
import com.example.lms.academic.assessment.entity.AssessmentQuestion;
import com.example.lms.academic.assessment.enums.AssessmentAnswerCorrectnessStatus;
import com.example.lms.academic.assessment.enums.AssessmentQuestionType;
import com.example.lms.academic.assessment.service.AssessmentAutoEvaluationServiceImpl;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class AssessmentAutoEvaluationServiceImplTest {

    private final AssessmentAutoEvaluationServiceImpl service = new AssessmentAutoEvaluationServiceImpl();

    @Test
    void shouldAwardPartialMarksForValidMultipleChoiceSubset() {
        AssessmentQuestion question = multipleChoiceQuestion();
        AssessmentAnswer answer = AssessmentAnswer.builder()
                .question(question)
                .selectedOptions(List.of(AssessmentAnswerOption.builder()
                        .option(question.getOptions().get(0))
                        .build()))
                .build();

        service.evaluateAnswers(AssessmentAttempt.builder().build(), List.of(answer));

        assertThat(answer.getCorrectnessStatus()).isEqualTo(AssessmentAnswerCorrectnessStatus.PARTIAL);
        assertThat(answer.getAwardedMarks()).isEqualByComparingTo("5.00");
    }

    @Test
    void shouldMarkSubjectiveAnswersPendingForManualEvaluation() {
        AssessmentQuestion question = AssessmentQuestion.builder()
                .questionType(AssessmentQuestionType.LONG_ANSWER)
                .marks(new BigDecimal("15.00"))
                .negativeMarks(BigDecimal.ZERO)
                .build();
        AssessmentAnswer answer = AssessmentAnswer.builder()
                .question(question)
                .subjectiveAnswerText("Detailed essay")
                .build();

        service.evaluateAnswers(AssessmentAttempt.builder().build(), List.of(answer));

        assertThat(answer.getCorrectnessStatus()).isEqualTo(AssessmentAnswerCorrectnessStatus.PENDING);
        assertThat(answer.getAwardedMarks()).isNull();
    }

    private AssessmentQuestion multipleChoiceQuestion() {
        AssessmentQuestion question = AssessmentQuestion.builder()
                .questionType(AssessmentQuestionType.MULTIPLE_CHOICE)
                .marks(new BigDecimal("10.00"))
                .negativeMarks(new BigDecimal("1.00"))
                .build();

        question.replaceOptions(List.of(
                AssessmentOption.builder().id(1L).correct(true).sortOrder(1).optionText("A").build(),
                AssessmentOption.builder().id(2L).correct(true).sortOrder(2).optionText("B").build(),
                AssessmentOption.builder().id(3L).correct(false).sortOrder(3).optionText("C").build()
        ));
        return question;
    }
}
