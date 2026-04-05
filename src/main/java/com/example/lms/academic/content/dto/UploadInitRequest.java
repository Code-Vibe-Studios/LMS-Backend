package com.example.lms.academic.content.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.example.lms.academic.content.enums.CourseContentStatus;
import com.example.lms.academic.content.enums.CourseContentType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record UploadInitRequest(
        @NotNull(message = "Batch id is required")
        Long batchId,

        @NotNull(message = "Course id is required")
        Long courseId,

        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must be at most 200 characters")
        String title,

        @Size(max = 5000, message = "Description must be at most 5000 characters")
        String description,

        CourseContentType contentType,

        @JsonAlias({"fileName", "filename"})
        @NotBlank(message = "Original file name is required")
        @Size(max = 255, message = "Original file name must be at most 255 characters")
        String originalFileName,

        @JsonAlias({"fileType", "contentTypeMime"})
        @NotBlank(message = "Mime type is required")
        @Size(max = 255, message = "Mime type must be at most 255 characters")
        String mimeType,

        @JsonAlias("size")
        @NotNull(message = "File size is required")
        @Positive(message = "File size must be greater than zero")
        Long fileSize,

        @PositiveOrZero(message = "Order index must be zero or greater")
        Integer orderIndex,

        CourseContentStatus status
) {
    @AssertTrue(message = "Upload initialization supports only DRAFT or PUBLISHED status")
    public boolean isAllowedUploadStatus() {
        return status == null || status == CourseContentStatus.DRAFT || status == CourseContentStatus.PUBLISHED;
    }
}
