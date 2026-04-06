package com.example.lms.academic.liveclass.service;

import com.example.lms.academic.liveclass.dto.PlaybackUrlResponse;
import com.example.lms.academic.liveclass.dto.RecordingFinalizedRequest;
import com.example.lms.academic.liveclass.dto.RecordingResponse;
import com.example.lms.academic.liveclass.entity.LiveClassRecording;
import com.example.lms.academic.liveclass.entity.LiveClassSession;
import com.example.lms.academic.liveclass.enums.LiveClassRecordingStatus;
import com.example.lms.academic.liveclass.enums.LiveClassStatus;
import com.example.lms.academic.liveclass.mapper.LiveClassMapper;
import com.example.lms.academic.liveclass.repository.LiveClassRecordingRepository;
import com.example.lms.academic.liveclass.repository.LiveClassSessionRepository;
import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.storage.dto.StorageObjectMetadata;
import com.example.lms.storage.enums.StorageProviderType;
import com.example.lms.storage.service.StorageService;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class LiveClassRecordingServiceImpl implements LiveClassRecordingService {

    private final LiveClassRecordingRepository liveClassRecordingRepository;
    private final LiveClassSessionRepository liveClassSessionRepository;
    private final LiveClassAuthorizationService authorizationService;
    private final LiveClassMapper liveClassMapper;
    private final StorageService storageService;

    @Override
    public void markRecordingProcessing(LiveClassSession session) {
        session.setRecordingStatus(
                session.isAutoRecordEnabled() ? LiveClassRecordingStatus.PROCESSING : LiveClassRecordingStatus.NOT_STARTED);
        liveClassSessionRepository.save(session);
        log.info("Marked live class recording processing sessionId={} status={}", session.getId(), session.getRecordingStatus());
    }

    @Override
    public RecordingResponse finalizeRecording(RecordingFinalizedRequest request) {
        LiveClassSession session = liveClassSessionRepository.findByRoomName(request.roomName())
                .orElseThrow(() -> new ResourceNotFoundException("Live class session not found for room"));
        if (!session.getId().equals(request.sessionId())) {
            throw new ResourceNotFoundException("Live class session not found for finalized recording");
        }

        StorageObjectMetadata metadata = storageService.headObject(request.objectKey());
        Long sizeBytes = metadata.contentLength() != null ? metadata.contentLength() : request.sizeBytes();
        String mimeType = StringUtils.hasText(metadata.contentType()) ? metadata.contentType() : request.mimeType();

        LiveClassRecording recording = liveClassRecordingRepository.findBySessionIdAndInstituteId(
                        session.getId(),
                        session.getInstitute().getId())
                .orElseGet(() -> LiveClassRecording.builder()
                        .session(session)
                        .build());

        recording.setStorageProvider(StorageProviderType.R2);
        recording.setBucketName(storageService.getBucketName());
        recording.setObjectKey(request.objectKey());
        recording.setOriginalFileName(request.fileName().trim());
        recording.setMimeType(mimeType);
        recording.setSizeBytes(sizeBytes);
        recording.setDurationSeconds(request.durationSeconds());
        recording.setChecksum(request.checksum());
        recording.setRecordingStartedAt(request.recordingStartedAt());
        recording.setRecordingEndedAt(request.recordingEndedAt());
        recording.setProcessingStatus(LiveClassRecordingStatus.AVAILABLE);
        recording.setVisibleToStudents(request.visibleToStudents() == null || request.visibleToStudents());

        LiveClassRecording savedRecording = liveClassRecordingRepository.save(recording);
        session.setRecordingStatus(LiveClassRecordingStatus.AVAILABLE);
        if (session.getActualStartAt() == null && request.recordingStartedAt() != null) {
            session.setActualStartAt(request.recordingStartedAt());
        }
        if (session.getActualEndAt() == null) {
            session.setActualEndAt(request.recordingEndedAt() != null ? request.recordingEndedAt() : Instant.now());
        }
        if (session.getStatus() != LiveClassStatus.CANCELLED) {
            session.setStatus(LiveClassStatus.COMPLETED);
        }
        liveClassSessionRepository.save(session);

        log.info(
                "Finalized live class recording sessionId={} roomName={} objectKey={} sizeBytes={} mimeType={}",
                session.getId(),
                session.getRoomName(),
                savedRecording.getObjectKey(),
                savedRecording.getSizeBytes(),
                savedRecording.getMimeType());
        return liveClassMapper.toRecordingResponse(savedRecording);
    }

    @Override
    @Transactional(readOnly = true)
    public RecordingResponse getAuthorizedRecording(AuthenticatedUser currentUser, Long recordingId) {
        authorizationService.requireStudent(currentUser);
        LiveClassRecording recording = liveClassRecordingRepository.findVisibleToStudentById(
                        recordingId,
                        currentUser.instituteId(),
                        currentUser.id(),
                        LiveClassRecordingStatus.AVAILABLE)
                .orElseThrow(() -> new ResourceNotFoundException("Recording not found"));
        return liveClassMapper.toRecordingResponse(recording);
    }

    @Override
    @Transactional(readOnly = true)
    public PlaybackUrlResponse generatePlaybackUrl(AuthenticatedUser currentUser, Long recordingId) {
        authorizationService.requireStudent(currentUser);
        LiveClassRecording recording = liveClassRecordingRepository.findVisibleToStudentById(
                        recordingId,
                        currentUser.instituteId(),
                        currentUser.id(),
                        LiveClassRecordingStatus.AVAILABLE)
                .orElseThrow(() -> new ResourceNotFoundException("Recording not found"));
        var presigned = storageService.generatePresignedGetUrl(recording.getObjectKey(), recording.getOriginalFileName(), 600);
        return new PlaybackUrlResponse(presigned.url(), presigned.expiresAt(), false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecordingResponse> listStudentRecordings(AuthenticatedUser currentUser, Long batchId, Long courseId) {
        authorizationService.requireStudent(currentUser);
        if (batchId != null) {
            authorizationService.validateStudentAssignedToBatch(batchId, currentUser.id(), currentUser.instituteId());
        }
        if (courseId != null) {
            authorizationService.getCourse(currentUser.instituteId(), courseId);
        }
        return liveClassRecordingRepository.findVisibleToStudent(
                        currentUser.instituteId(),
                        currentUser.id(),
                        LiveClassRecordingStatus.AVAILABLE,
                        batchId,
                        courseId)
                .stream()
                .map(liveClassMapper::toRecordingResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RecordingResponse getSessionRecording(Long instituteId, Long sessionId) {
        return liveClassRecordingRepository.findBySessionIdAndInstituteId(sessionId, instituteId)
                .map(liveClassMapper::toRecordingResponse)
                .orElse(null);
    }
}
