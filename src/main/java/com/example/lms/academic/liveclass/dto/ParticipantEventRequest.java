package com.example.lms.academic.liveclass.dto;

import com.example.lms.academic.liveclass.enums.LiveClassParticipantEventType;
import com.example.lms.common.enums.RoleType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record ParticipantEventRequest(
        Long userId,
        RoleType role,

        @NotNull(message = "Event type is required")
        LiveClassParticipantEventType eventType,

        Instant eventAt
) {

    @AssertTrue(message = "Role must be TEACHER, STUDENT, or INSTITUTE_ADMIN")
    public boolean isSupportedRole() {
        return role == null
                || role == RoleType.TEACHER
                || role == RoleType.STUDENT
                || role == RoleType.INSTITUTE_ADMIN;
    }
}
