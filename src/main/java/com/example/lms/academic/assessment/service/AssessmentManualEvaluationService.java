package com.example.lms.academic.assessment.service;

import com.example.lms.academic.assessment.dto.EvaluateAssessmentAttemptRequest;
import com.example.lms.academic.assessment.entity.AssessmentAttempt;
import com.example.lms.academic.assessment.entity.AssessmentAnswer;
import java.util.List;

public interface AssessmentManualEvaluationService {

    void applyEvaluations(
            AssessmentAttempt attempt,
            List<AssessmentAnswer> answers,
            EvaluateAssessmentAttemptRequest request);
}
