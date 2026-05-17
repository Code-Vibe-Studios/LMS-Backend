package com.example.lms.academic.assessment.dto;

import java.util.List;

public record AssessmentListResponse(
        List<AssessmentSummaryResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last
) {
}
