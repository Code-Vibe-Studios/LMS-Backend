package com.example.lms.academic.batch.dto;

import com.example.lms.common.enums.Status;

public record BatchStudentResponse(
        Long id,
        Long studentId,
        String fullName,
        String email,
        Status status
) {
}
