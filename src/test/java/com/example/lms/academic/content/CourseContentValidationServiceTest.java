package com.example.lms.academic.content;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.lms.academic.content.dto.UploadInitRequest;
import com.example.lms.academic.content.enums.CourseContentStatus;
import com.example.lms.academic.content.enums.CourseContentType;
import com.example.lms.academic.content.service.CourseContentValidationService;
import com.example.lms.common.exception.FileSizeLimitExceededException;
import com.example.lms.common.exception.InvalidFileTypeException;
import com.example.lms.storage.config.StorageProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CourseContentValidationServiceTest {

    private final CourseContentValidationService validationService =
            new CourseContentValidationService(new StorageProperties());

    @ParameterizedTest
    @CsvSource({
            "image/png, IMAGE",
            "image/jpeg, IMAGE",
            "video/mp4, VIDEO",
            "video/x-matroska, VIDEO",
            "application/pdf, DOCUMENT",
            "application/msword, DOCUMENT",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document, DOCUMENT",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation, DOCUMENT",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet, DOCUMENT",
            "text/plain, DOCUMENT",
            "application/zip, DOCUMENT"
    })
    void shouldResolveExpandedSupportedMimeTypes(String mimeType, CourseContentType expectedContentType) {
        assertThat(validationService.isAllowedMimeType(mimeType)).isTrue();
        assertThat(validationService.resolveContentType(mimeType)).isEqualTo(expectedContentType);
    }

    @ParameterizedTest
    @CsvSource({
            "application/x-msdownload, malware.exe",
            "text/javascript, bootstrap.js"
    })
    void shouldRejectUnsupportedMimeTypes(String mimeType, String originalFileName) {
        assertThat(validationService.isAllowedMimeType(mimeType)).isFalse();
        assertThat(validationService.resolveContentType(mimeType)).isEqualTo(CourseContentType.OTHER);

        assertThatThrownBy(() -> validationService.validateUploadInitRequest(uploadInitRequest(originalFileName, mimeType, 1024L)))
                .isInstanceOf(InvalidFileTypeException.class)
                .hasMessage("Unsupported file type: " + mimeType);
    }

    @Test
    void shouldApplyCategorySpecificFileSizeLimits() {
        assertThatThrownBy(() -> validationService.validateUploadInitRequest(
                uploadInitRequest("large-video.mp4", "video/mp4", 524288001L)))
                .isInstanceOf(FileSizeLimitExceededException.class)
                .hasMessageContaining("Maximum allowed video file size");

        assertThatThrownBy(() -> validationService.validateUploadInitRequest(
                uploadInitRequest("large-image.png", "image/png", 10485761L)))
                .isInstanceOf(FileSizeLimitExceededException.class)
                .hasMessageContaining("Maximum allowed image file size");

        assertThatThrownBy(() -> validationService.validateUploadInitRequest(
                uploadInitRequest(
                        "large-document.docx",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        20971521L)))
                .isInstanceOf(FileSizeLimitExceededException.class)
                .hasMessageContaining("Maximum allowed document file size");
    }

    private UploadInitRequest uploadInitRequest(String originalFileName, String mimeType, long fileSize) {
        return new UploadInitRequest(
                1L,
                1L,
                "Expanded MIME upload",
                "Validation test",
                null,
                originalFileName,
                mimeType,
                fileSize,
                0,
                CourseContentStatus.DRAFT
        );
    }
}
