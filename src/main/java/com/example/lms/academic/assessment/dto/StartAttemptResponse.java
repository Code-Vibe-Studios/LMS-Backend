package com.example.lms.academic.assessment.dto;

import com.example.lms.academic.assessment.enums.AssessmentAttemptStatus;
import java.time.Instant;

public record StartAttemptResponse(
        Long attemptId,
        Long assessmentId,
        Integer attemptNumber,
        AssessmentAttemptStatus status,
        Instant startedAt,
        Instant dueAt
) {
}
