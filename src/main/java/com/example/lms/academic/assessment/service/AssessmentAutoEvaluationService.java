package com.example.lms.academic.assessment.service;

import com.example.lms.academic.assessment.entity.AssessmentAttempt;
import com.example.lms.academic.assessment.entity.AssessmentAnswer;
import java.util.List;

public interface AssessmentAutoEvaluationService {

    void evaluateAnswers(AssessmentAttempt attempt, List<AssessmentAnswer> answers);
}
