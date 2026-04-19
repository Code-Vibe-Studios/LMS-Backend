package com.example.lms.academic.assessment.dto;

import com.example.lms.academic.assessment.enums.AssessmentAttemptStatus;
import com.example.lms.academic.assessment.enums.AssessmentEvaluationStatus;
import com.example.lms.academic.assessment.enums.AssessmentResultStatus;
import com.example.lms.academic.assessment.enums.AssessmentStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record InstituteAssessmentResultItemResponse(
        Long resultId,
        Long assessmentId,
        String assessmentTitle,
        AssessmentStatus assessmentStatus,
        Long courseId,
        String courseTitle,
        Long batchId,
        String batchName,
        Long teacherId,
        String teacherName,
        Long attemptId,
        Integer attemptNumber,
        AssessmentAttemptStatus attemptStatus,
        Long studentId,
        String studentName,
        BigDecimal obtainedMarks,
        BigDecimal percentage,
        AssessmentResultStatus resultStatus,
        AssessmentEvaluationStatus evaluationStatus,
        Instant submittedAt,
        Instant publishedAt
) {
}
