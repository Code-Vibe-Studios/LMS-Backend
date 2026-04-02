package com.example.lms.institute.dto;

import java.util.List;

public record PaginatedInstituteResponse(
        List<InstituteListItemResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last
) {
}

