package com.example.lms.academic.batch.dto;

import com.example.lms.common.enums.Status;

public record BatchTeacherResponse(
        Long id,
        Long teacherId,
        String fullName,
        String email,
        Status status
) {
}
