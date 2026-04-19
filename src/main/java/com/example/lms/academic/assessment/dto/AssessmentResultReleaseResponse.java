package com.example.lms.academic.assessment.dto;

public record AssessmentResultReleaseResponse(
        Long assessmentId,
        int releasedCount,
        int skippedCount
) {
}
