package com.example.lms.academic.liveclass.service;

import com.example.lms.academic.liveclass.dto.PlaybackUrlResponse;
import com.example.lms.academic.liveclass.dto.RecordingFinalizedRequest;
import com.example.lms.academic.liveclass.dto.RecordingDebugResponse;
import com.example.lms.academic.liveclass.dto.RecordingResponse;
import com.example.lms.academic.liveclass.dto.RecordingStatusUpdateRequest;
import com.example.lms.academic.liveclass.dto.RecordingStatusUpdateResponse;
import com.example.lms.academic.liveclass.dto.RecordingUploadInitRequest;
import com.example.lms.academic.liveclass.dto.RecordingUploadInitResponse;
import com.example.lms.academic.liveclass.entity.LiveClassSession;
import com.example.lms.security.service.AuthenticatedUser;
import java.util.List;

public interface LiveClassRecordingService {

    void markRecordingProcessing(LiveClassSession session);

    RecordingUploadInitResponse prepareRecordingUpload(RecordingUploadInitRequest request);

    RecordingStatusUpdateResponse updateRecordingStatus(RecordingStatusUpdateRequest request);

    RecordingResponse finalizeRecording(RecordingFinalizedRequest request);

    RecordingResponse getAuthorizedRecording(AuthenticatedUser currentUser, Long recordingId);

    PlaybackUrlResponse generatePlaybackUrl(AuthenticatedUser currentUser, Long recordingId);

    List<RecordingResponse> listStudentRecordings(AuthenticatedUser currentUser, Long batchId, Long courseId);

    RecordingResponse getSessionRecording(Long instituteId, Long sessionId);

    RecordingDebugResponse getRecordingDebug(String sessionId);
}
