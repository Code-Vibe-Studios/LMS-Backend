package com.example.lms.academic.assessment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentAnswer;
import com.example.lms.academic.assessment.entity.AssessmentAttempt;
import com.example.lms.academic.assessment.entity.AssessmentQuestion;
import com.example.lms.academic.assessment.entity.AssessmentResult;
import com.example.lms.academic.assessment.enums.AssessmentAttemptStatus;
import com.example.lms.academic.assessment.enums.AssessmentEvaluationStatus;
import com.example.lms.academic.assessment.enums.AssessmentQuestionType;
import com.example.lms.academic.assessment.enums.AssessmentResultStatus;
import com.example.lms.academic.assessment.email.AssessmentEmailNotificationService;
import com.example.lms.academic.assessment.enums.ResultPublishMode;
import com.example.lms.academic.assessment.repository.AssessmentAttemptRepository;
import com.example.lms.academic.assessment.repository.AssessmentResultRepository;
import com.example.lms.academic.assessment.service.AssessmentResultServiceImpl;
import com.example.lms.user.repository.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AssessmentResultServiceImplTest {

    @Mock
    private AssessmentResultRepository assessmentResultRepository;

    @Mock
    private AssessmentAttemptRepository assessmentAttemptRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AssessmentEmailNotificationService assessmentEmailNotificationService;

    @InjectMocks
    private AssessmentResultServiceImpl assessmentResultService;

    @Test
    void shouldAutoPublishImmediateFullyEvaluatedResult() {
        Assessment assessment = assessment(ResultPublishMode.IMMEDIATE);
        AssessmentAttempt attempt = AssessmentAttempt.builder()
                .id(10L)
                .assessment(assessment)
                .status(AssessmentAttemptStatus.SUBMITTED)
                .build();
        AssessmentAnswer answer = AssessmentAnswer.builder()
                .question(AssessmentQuestion.builder()
                        .questionType(AssessmentQuestionType.SINGLE_CHOICE)
                        .marks(new BigDecimal("10.00"))
                        .build())
                .awardedMarks(new BigDecimal("10.00"))
                .build();

        when(assessmentResultRepository.findByAttempt_Id(10L)).thenReturn(Optional.empty());
        when(assessmentResultRepository.save(any(AssessmentResult.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(assessmentAttemptRepository.save(any(AssessmentAttempt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AssessmentResult result = assessmentResultService.recalculateResult(attempt, List.of(answer), null);

        assertThat(result.getEvaluationStatus()).isEqualTo(AssessmentEvaluationStatus.EVALUATED);
        assertThat(result.getResultStatus()).isEqualTo(AssessmentResultStatus.PASS);
        assertThat(result.getPublishedAt()).isNotNull();
        assertThat(result.isPublished()).isTrue();
        assertThat(attempt.getStatus()).isEqualTo(AssessmentAttemptStatus.RESULT_PUBLISHED);
        verify(assessmentEmailNotificationService).notifyResultPublished(result, null, true);
    }

    @Test
    void shouldKeepManualReleaseResultsUnpublishedUntilExplicitRelease() {
        Assessment assessment = assessment(ResultPublishMode.MANUAL_RELEASE);
        AssessmentAttempt attempt = AssessmentAttempt.builder()
                .id(20L)
                .assessment(assessment)
                .status(AssessmentAttemptStatus.SUBMITTED)
                .build();
        AssessmentAnswer answer = AssessmentAnswer.builder()
                .question(AssessmentQuestion.builder()
                        .questionType(AssessmentQuestionType.SHORT_ANSWER)
                        .marks(new BigDecimal("10.00"))
                        .build())
                .awardedMarks(new BigDecimal("8.00"))
                .build();

        when(assessmentResultRepository.findByAttempt_Id(20L)).thenReturn(Optional.empty());
        when(assessmentResultRepository.save(any(AssessmentResult.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(assessmentAttemptRepository.save(any(AssessmentAttempt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AssessmentResult result = assessmentResultService.recalculateResult(attempt, List.of(answer), null);

        assertThat(result.getEvaluationStatus()).isEqualTo(AssessmentEvaluationStatus.EVALUATED);
        assertThat(result.getPublishedAt()).isNull();
        assertThat(result.isPublished()).isFalse();
        assertThat(result.getPercentage()).isEqualByComparingTo("80.00");
        assertThat(attempt.getStatus()).isEqualTo(AssessmentAttemptStatus.MANUALLY_EVALUATED);
    }

    private Assessment assessment(ResultPublishMode publishMode) {
        return Assessment.builder()
                .id(1L)
                .totalMarks(new BigDecimal("10.00"))
                .passMarks(new BigDecimal("4.00"))
                .resultPublishMode(publishMode)
                .build();
    }
}
