package com.example.lms.academic.assessment.service;

import com.example.lms.academic.assessment.dto.AssessmentResultReleaseResponse;
import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentAttempt;
import com.example.lms.academic.assessment.entity.AssessmentAnswer;
import com.example.lms.academic.assessment.entity.AssessmentResult;
import java.util.List;

public interface AssessmentResultService {

    AssessmentResult recalculateResult(AssessmentAttempt attempt, List<AssessmentAnswer> answers, Long evaluatedByUserId);

    AssessmentResultReleaseResponse releaseResults(Assessment assessment);

    AssessmentResult publishResult(
            AssessmentAttempt attempt,
            Long publishedByUserId,
            boolean notifyStudent,
            String customEmailMessage);

    AssessmentResultReleaseResponse bulkPublishResults(
            Assessment assessment,
            Long publishedByUserId,
            boolean notifyStudents,
            String customEmailMessage);
}
