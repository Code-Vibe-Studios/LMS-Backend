package com.example.lms.academic.liveclass.mapper;

import com.example.lms.academic.liveclass.dto.LiveClassDetailResponse;
import com.example.lms.academic.liveclass.dto.LiveClassSummaryResponse;
import com.example.lms.academic.liveclass.dto.RecordingResponse;
import com.example.lms.academic.liveclass.entity.LiveClassSession;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public class LiveClassMapper {

    public LiveClassSummaryResponse toSummaryResponse(LiveClassSession session) {
        Long recordingAvailabilityEtaSeconds = calculateRecordingAvailabilityEtaSeconds(session.getRecordingEstimatedAvailableAt());
        return new LiveClassSummaryResponse(
                session.getId(),
                session.getCourse().getId(),
                session.getCourse().getTitle(),
                session.getBatch().getId(),
                session.getBatch().getName(),
                session.getHostTeacher().getId(),
                session.getHostTeacher().getFirstName() + " " + session.getHostTeacher().getLastName(),
                session.getTitle(),
                session.getDescription(),
                session.getProvider(),
                session.getStatus(),
                session.getRecordingStatus(),
                session.getRecordingProcessingStartedAt(),
                session.getRecordingEstimatedAvailableAt(),
                recordingAvailabilityEtaSeconds,
                session.getRecordingProgressPercent(),
                session.getRecordingStatusMessage(),
                session.getRecordingFailureReason(),
                session.getScheduledStartAt(),
                session.getScheduledEndAt(),
                session.getActualStartAt(),
                session.getActualEndAt(),
                session.isAutoRecordEnabled(),
                session.isAttendanceRequired()
        );
    }

    public LiveClassDetailResponse toDetailResponse(LiveClassSession session, RecordingResponse recording) {
        Long recordingAvailabilityEtaSeconds = calculateRecordingAvailabilityEtaSeconds(session.getRecordingEstimatedAvailableAt());
        return new LiveClassDetailResponse(
                session.getId(),
                session.getInstitute().getId(),
                session.getCourse().getId(),
                session.getCourse().getTitle(),
                session.getBatch().getId(),
                session.getBatch().getName(),
                session.getHostTeacher().getId(),
                session.getHostTeacher().getFirstName() + " " + session.getHostTeacher().getLastName(),
                session.getCreatedByAdmin().getId(),
                session.getCreatedByAdmin().getFirstName() + " " + session.getCreatedByAdmin().getLastName(),
                session.getTitle(),
                session.getDescription(),
                session.getProvider(),
                session.getJitsiDomain(),
                session.getRoomName(),
                session.getStatus(),
                session.getRecordingStatus(),
                session.getRecordingProcessingStartedAt(),
                session.getRecordingEstimatedAvailableAt(),
                recordingAvailabilityEtaSeconds,
                session.getRecordingProgressPercent(),
                session.getRecordingStatusMessage(),
                session.getRecordingFailureReason(),
                session.getScheduledStartAt(),
                session.getScheduledEndAt(),
                session.getActualStartAt(),
                session.getActualEndAt(),
                session.isAutoRecordEnabled(),
                session.isAttendanceRequired(),
                recording,
                session.getCreatedAt(),
                session.getUpdatedAt()
        );
    }

    public RecordingResponse toRecordingResponse(com.example.lms.academic.liveclass.entity.LiveClassRecording recording) {
        if (recording == null) {
            return null;
        }
        return new RecordingResponse(
                recording.getId(),
                recording.getSession().getId(),
                recording.getSession().getTitle(),
                recording.getSession().getCourse().getId(),
                recording.getSession().getCourse().getTitle(),
                recording.getSession().getBatch().getId(),
                recording.getSession().getBatch().getName(),
                recording.getOriginalFileName(),
                recording.getMimeType(),
                recording.getSizeBytes(),
                recording.getDurationSeconds(),
                recording.getChecksum(),
                recording.getRecordingStartedAt(),
                recording.getRecordingEndedAt(),
                recording.getProcessingStatus(),
                recording.isVisibleToStudents(),
                recording.getCreatedAt()
        );
    }

    private Long calculateRecordingAvailabilityEtaSeconds(Instant recordingEstimatedAvailableAt) {
        if (recordingEstimatedAvailableAt == null) {
            return null;
        }

        long etaSeconds = Duration.between(Instant.now(), recordingEstimatedAvailableAt).getSeconds();
        return Math.max(0L, etaSeconds);
    }
}
