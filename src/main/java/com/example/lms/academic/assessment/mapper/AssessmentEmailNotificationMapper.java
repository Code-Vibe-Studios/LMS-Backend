package com.example.lms.academic.assessment.mapper;

import com.example.lms.academic.assessment.dto.EmailNotificationResponse;
import com.example.lms.academic.assessment.entity.AssessmentEmailNotification;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AssessmentEmailNotificationMapper {

    @Mapping(target = "assessmentId", source = "assessment.id")
    @Mapping(target = "attemptId", source = "attempt.id")
    @Mapping(target = "recipientUserId", source = "recipientUser.id")
    EmailNotificationResponse toResponse(AssessmentEmailNotification notification);
}
