package com.example.lms.academic.content.dto;

import java.util.List;

public record CourseContentListResponse(
        List<CourseContentResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last
) {
}
