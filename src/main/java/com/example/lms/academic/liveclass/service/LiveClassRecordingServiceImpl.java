package com.example.lms.academic.liveclass.service;

import com.example.lms.academic.liveclass.dto.PlaybackUrlResponse;
import com.example.lms.academic.liveclass.dto.RecordingFinalizedRequest;
import com.example.lms.academic.liveclass.dto.RecordingResponse;
import com.example.lms.academic.liveclass.dto.RecordingStatusUpdateRequest;
import com.example.lms.academic.liveclass.dto.RecordingStatusUpdateResponse;
import com.example.lms.academic.liveclass.dto.RecordingUploadInitRequest;
import com.example.lms.academic.liveclass.dto.RecordingUploadInitResponse;
import com.example.lms.academic.liveclass.entity.LiveClassRecording;
import com.example.lms.academic.liveclass.entity.LiveClassSession;
import com.example.lms.academic.liveclass.enums.LiveClassRecordingStatus;
import com.example.lms.academic.liveclass.enums.LiveClassStatus;
import com.example.lms.academic.liveclass.mapper.LiveClassMapper;
import com.example.lms.academic.liveclass.repository.LiveClassRecordingRepository;
import com.example.lms.academic.liveclass.repository.LiveClassSessionRepository;
import com.example.lms.common.exception.BusinessRuleException;
import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.storage.dto.StorageObjectMetadata;
import com.example.lms.storage.enums.StorageProviderType;
import com.example.lms.storage.service.StorageService;
import java.time.Duration;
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

    private static final String STATUS_CALLBACK_PATH = "/api/v1/internal/jitsi/recordings/status";
    private static final String FINALIZE_CALLBACK_PATH = "/api/v1/internal/jitsi/recordings/finalized";
    private static final String DEFAULT_PROCESSING_MESSAGE = "Recording is being processed for secure playback.";
    private static final String AVAILABLE_MESSAGE = "Recording is available for playback.";
    private static final String DISABLED_MESSAGE = "Recording is disabled for this session.";

    private final LiveClassRecordingRepository liveClassRecordingRepository;
    private final LiveClassSessionRepository liveClassSessionRepository;
    private final LiveClassAuthorizationService authorizationService;
    private final LiveClassMapper liveClassMapper;
    private final StorageService storageService;
    private final JitsiRecordingSupportService jitsiRecordingSupportService;

    @Override
    public void markRecordingProcessing(LiveClassSession session) {
        if (!session.isAutoRecordEnabled()) {
            session.setRecordingStatus(LiveClassRecordingStatus.NOT_STARTED);
            clearProcessingMetadata(session);
            session.setRecordingStatusMessage(DISABLED_MESSAGE);
            liveClassSessionRepository.save(session);
            log.info("Recording disabled for sessionId={} status={}", session.getId(), session.getRecordingStatus());
            return;
        }

        if (!jitsiRecordingSupportService.isManagedRecordingSupported(session.getJitsiDomain())) {
            session.setRecordingStatus(LiveClassRecordingStatus.FAILED);
            session.setRecordingFailureReason(jitsiRecordingSupportService.getUnsupportedRecordingReason(session.getJitsiDomain()));
            session.setRecordingStatusMessage(session.getRecordingFailureReason());
            session.setRecordingEstimatedAvailableAt(null);
            session.setRecordingProgressPercent(null);
            if (session.getRecordingProcessingStartedAt() == null) {
                session.setRecordingProcessingStartedAt(Instant.now());
            }
            liveClassSessionRepository.save(session);
            log.warn(
                    "Recording failed immediately for sessionId={} because managed recording is unsupported for domain={}",
                    session.getId(),
                    session.getJitsiDomain()
            );
            return;
        }

        applyProcessingUpdate(
                session,
                session.getRecordingProcessingStartedAt() == null ? Instant.now() : session.getRecordingProcessingStartedAt(),
                session.getRecordingEstimatedAvailableAt(),
                session.getRecordingProgressPercent() == null ? 0 : session.getRecordingProgressPercent(),
                DEFAULT_PROCESSING_MESSAGE
        );
        liveClassSessionRepository.save(session);
        log.info("Marked live class recording processing sessionId={} status={}", session.getId(), session.getRecordingStatus());
    }

    @Override
    public RecordingUploadInitResponse prepareRecordingUpload(RecordingUploadInitRequest request) {
        LiveClassSession session = resolveManagedRecordingSession(request.sessionId(), request.roomName());
        ensureUploadEligible(session);

        boolean visibleToStudents = request.visibleToStudents() == null || request.visibleToStudents();
        String mimeType = request.mimeType().trim();
        String objectKey = storageService.buildSessionRecordingObjectKey(
                session.getInstitute().getId(),
                session.getCourse().getId(),
                session.getBatch().getId(),
                session.getId(),
                request.fileName().trim()
        );
        var upload = storageService.generatePresignedUploadUrl(objectKey, mimeType);

        applyProcessingUpdate(
                session,
                session.getRecordingProcessingStartedAt() == null ? Instant.now() : session.getRecordingProcessingStartedAt(),
                session.getRecordingEstimatedAvailableAt(),
                session.getRecordingProgressPercent() == null ? 0 : session.getRecordingProgressPercent(),
                "Recording upload initialized successfully."
        );
        liveClassSessionRepository.save(session);

        log.info(
                "Prepared recording upload sessionId={} roomName={} objectKey={} visibleToStudents={}",
                session.getId(),
                session.getRoomName(),
                objectKey,
                visibleToStudents
        );

        return new RecordingUploadInitResponse(
                session.getId(),
                session.getRoomName(),
                storageService.getBucketName(),
                objectKey,
                mimeType,
                visibleToStudents,
                upload,
                STATUS_CALLBACK_PATH,
                FINALIZE_CALLBACK_PATH,
                InternalJitsiRequestValidator.SHARED_SECRET_HEADER
        );
    }

    @Override
    public RecordingStatusUpdateResponse updateRecordingStatus(RecordingStatusUpdateRequest request) {
        LiveClassSession session = resolveManagedRecordingSession(request.sessionId(), request.roomName());

        if (request.status() == LiveClassRecordingStatus.PROCESSING) {
            applyProcessingUpdate(
                    session,
                    request.processingStartedAt() != null ? request.processingStartedAt()
                            : (session.getRecordingProcessingStartedAt() != null ? session.getRecordingProcessingStartedAt() : Instant.now()),
                    request.estimatedAvailableAt(),
                    request.recordingProgressPercent(),
                    normalizeStatusMessage(request.statusMessage(), DEFAULT_PROCESSING_MESSAGE)
            );
        } else {
            session.setRecordingStatus(LiveClassRecordingStatus.FAILED);
            session.setRecordingProcessingStartedAt(
                    request.processingStartedAt() != null ? request.processingStartedAt()
                            : (session.getRecordingProcessingStartedAt() != null ? session.getRecordingProcessingStartedAt() : Instant.now()));
            session.setRecordingEstimatedAvailableAt(null);
            session.setRecordingProgressPercent(request.recordingProgressPercent());
            session.setRecordingStatusMessage(normalizeStatusMessage(request.statusMessage(), request.failureReason().trim()));
            session.setRecordingFailureReason(request.failureReason().trim());
        }

        liveClassSessionRepository.save(session);
        log.info(
                "Updated recording status sessionId={} roomName={} status={} eta={} progress={}",
                session.getId(),
                session.getRoomName(),
                session.getRecordingStatus(),
                session.getRecordingEstimatedAvailableAt(),
                session.getRecordingProgressPercent()
        );
        return toStatusUpdateResponse(session);
    }

    @Override
    public RecordingResponse finalizeRecording(RecordingFinalizedRequest request) {
        LiveClassSession session = resolveManagedRecordingSession(request.sessionId(), request.roomName());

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
        if (session.getRecordingProcessingStartedAt() == null) {
            session.setRecordingProcessingStartedAt(Instant.now());
        }
        session.setRecordingEstimatedAvailableAt(null);
        session.setRecordingProgressPercent(100);
        session.setRecordingStatusMessage(AVAILABLE_MESSAGE);
        session.setRecordingFailureReason(null);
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

    private LiveClassSession resolveManagedRecordingSession(Long sessionId, String roomName) {
        LiveClassSession session = liveClassSessionRepository.findByRoomName(roomName)
                .orElseThrow(() -> new ResourceNotFoundException("Live class session not found for room"));
        if (!session.getId().equals(sessionId)) {
            throw new ResourceNotFoundException("Live class session not found for recording callback");
        }
        if (!jitsiRecordingSupportService.isManagedRecordingSupported(session.getJitsiDomain())) {
            throw new BusinessRuleException(jitsiRecordingSupportService.getUnsupportedRecordingReason(session.getJitsiDomain()));
        }
        return session;
    }

    private void ensureUploadEligible(LiveClassSession session) {
        if (!session.isAutoRecordEnabled()) {
            throw new BusinessRuleException("Automatic recording is disabled for this session");
        }
        if (session.getStatus() == LiveClassStatus.SCHEDULED) {
            throw new BusinessRuleException("Recording upload is not allowed before the live class starts");
        }
        if (session.getStatus() == LiveClassStatus.CANCELLED || session.getStatus() == LiveClassStatus.FAILED) {
            throw new BusinessRuleException("Recording upload is not allowed for this live class");
        }
        if (session.getRecordingStatus() == LiveClassRecordingStatus.AVAILABLE) {
            throw new BusinessRuleException("Recording is already available for this session");
        }
    }

    private void applyProcessingUpdate(
            LiveClassSession session,
            Instant processingStartedAt,
            Instant estimatedAvailableAt,
            Integer recordingProgressPercent,
            String statusMessage) {
        session.setRecordingStatus(LiveClassRecordingStatus.PROCESSING);
        session.setRecordingProcessingStartedAt(processingStartedAt);
        session.setRecordingEstimatedAvailableAt(estimatedAvailableAt);
        session.setRecordingProgressPercent(recordingProgressPercent);
        session.setRecordingStatusMessage(statusMessage);
        session.setRecordingFailureReason(null);
    }

    private void clearProcessingMetadata(LiveClassSession session) {
        session.setRecordingProcessingStartedAt(null);
        session.setRecordingEstimatedAvailableAt(null);
        session.setRecordingProgressPercent(null);
        session.setRecordingFailureReason(null);
    }

    private RecordingStatusUpdateResponse toStatusUpdateResponse(LiveClassSession session) {
        return new RecordingStatusUpdateResponse(
                session.getId(),
                session.getRoomName(),
                session.getRecordingStatus(),
                session.getRecordingProcessingStartedAt(),
                session.getRecordingEstimatedAvailableAt(),
                calculateAvailabilityEtaSeconds(session.getRecordingEstimatedAvailableAt()),
                session.getRecordingProgressPercent(),
                session.getRecordingStatusMessage(),
                session.getRecordingFailureReason()
        );
    }

    private Long calculateAvailabilityEtaSeconds(Instant estimatedAvailableAt) {
        if (estimatedAvailableAt == null) {
            return null;
        }

        long etaSeconds = Duration.between(Instant.now(), estimatedAvailableAt).getSeconds();
        return Math.max(0L, etaSeconds);
    }

    private String normalizeStatusMessage(String providedMessage, String fallbackMessage) {
        return StringUtils.hasText(providedMessage) ? providedMessage.trim() : fallbackMessage;
    }
}
