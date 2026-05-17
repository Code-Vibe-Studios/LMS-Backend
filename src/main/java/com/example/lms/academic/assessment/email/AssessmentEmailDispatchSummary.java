package com.example.lms.academic.assessment.email;

import java.util.List;

public record AssessmentEmailDispatchSummary(
        int queuedCount,
        int skippedCount,
        int failedCount
) {

    public boolean hasQueueFailure() {
        return failedCount > 0;
    }

    public List<String> warnings() {
        if (failedCount > 0) {
            return List.of("EMAIL_QUEUE_FAILED");
        }
        return List.of();
    }
}
