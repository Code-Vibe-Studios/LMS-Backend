package com.example.lms.academic.assessment.dto;

import com.example.lms.academic.assessment.enums.AssessmentStatus;
import com.example.lms.academic.assessment.enums.AssessmentType;
import com.example.lms.academic.assessment.enums.ResultPublishMode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record TeacherAssessmentDetailResponse(
        Long id,
        Long instituteId,
        Long courseId,
        String courseTitle,
        Long batchId,
        String batchName,
        Long createdByUserId,
        String createdByName,
        String title,
        String description,
        String instructions,
        AssessmentType type,
        BigDecimal totalMarks,
        BigDecimal passMarks,
        Integer durationMinutes,
        Instant startAt,
        Instant endAt,
        Integer maxAttempts,
        boolean allowLateSubmission,
        boolean shuffleQuestions,
        boolean shuffleOptions,
        ResultPublishMode resultPublishMode,
        AssessmentStatus status,
        long questionCount,
        long objectiveQuestionCount,
        long subjectiveQuestionCount,
        List<AssessmentQuestionResponse> questions,
        Instant createdAt,
        Instant updatedAt
) {
}
