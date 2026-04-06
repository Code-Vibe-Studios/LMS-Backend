package com.example.lms.academic.liveclass.dto;

public record AttendanceExportFile(
        String fileName,
        byte[] content
) {
}
