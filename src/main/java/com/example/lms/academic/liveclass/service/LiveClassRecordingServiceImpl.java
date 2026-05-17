package com.example.lms.academic.liveclass.service;

import com.example.lms.academic.batch.repository.BatchStudentRepository;
import com.example.lms.academic.liveclass.dto.PlaybackUrlResponse;
import com.example.lms.academic.liveclass.dto.RecordingDebugResponse;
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
import com.example.lms.common.exception.ConflictException;
import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.notification.email.EmailNotificationService;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.storage.dto.PresignedUploadUrlResponse;
import com.example.lms.storage.dto.StorageObjectMetadata;
import com.example.lms.storage.service.FileMetadataService;
import com.example.lms.storage.service.StorageObjectKeyValidator;
import com.example.lms.storage.service.StorageService;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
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
    private static final String FINALIZE_CALLBACK_PATH = "/api/v1/internal/jitsi/recordings/finalize";
    private static final String DEFAULT_RECORDING_MIME_TYPE = "video/mp4";

    private final LiveClassRecordingRepository liveClassRecordingRepository;
    private final LiveClassSessionRepository liveClassSessionRepository;
    private final BatchStudentRepository batchStudentRepository;
    private final LiveClassAuthorizationService authorizationService;
    private final LiveClassMapper liveClassMapper;
    private final StorageService storageService;
    private final FileMetadataService fileMetadataService;
    private final StorageObjectKeyValidator storageObjectKeyValidator;
    private final JitsiRecordingSupportService jitsiRecordingSupportService;
    private final EmailNotificationService emailNotificationService;

    @Override
    public void markRecordingProcessing(LiveClassSession session) {
        LiveClassRecordingStatus previousStatus = session.getRecordingStatus();
        if (previousStatus == LiveClassRecordingStatus.AVAILABLE || previousStatus == LiveClassRecordingStatus.FAILED) {
            session.setRecordingStatus(previousStatus);
        } else if (previousStatus == LiveClassRecordingStatus.RECORDING || previousStatus == LiveClassRecordingStatus.PROCESSING) {
            session.setRecordingStatus(LiveClassRecordingStatus.PROCESSING);
            session.setRecordingProcessingStartedAt(Instant.now());
            session.setRecordingProgressPercent(0);
            session.setRecordingStatusMessage("Recording is being processed.");
            session.setRecordingFailureReason(null);
        } else if (session.isAutoRecordEnabled()) {
            session.setRecordingStatus(LiveClassRecordingStatus.NOT_STARTED);
            session.setRecordingStatusMessage("Auto recording was requested, but no Jibri recording start signal was received.");
            session.setRecordingFailureReason(null);
        } else {
            session.setRecordingStatus(LiveClassRecordingStatus.NOT_STARTED);
            session.setRecordingStatusMessage(null);
            session.setRecordingFailureReason(null);
        }
        liveClassSessionRepository.save(session);
        log.info(
                "Recording status transition on class end sessionId={} roomName={} previousStatus={} newStatus={} autoRecordingEnabled={}",
                session.getId(),
                session.getRoomName(),
                previousStatus,
                session.getRecordingStatus(),
                session.isAutoRecordEnabled());
    }

    @Override
    public RecordingUploadInitResponse prepareRecordingUpload(RecordingUploadInitRequest request) {
        LiveClassSession session = resolveInternalSession(request.sessionId(), request.roomName());
        ensureManagedRecordingSupported(session);

        String fileName = request.fileName().trim();
        String mimeType = request.mimeType().trim();
        String objectKey = storageService.buildSessionRecordingObjectKey(
                session.getInstitute().getId(),
                session.getCourse().getId(),
                session.getBatch().getId(),
                session.getId(),
                fileName);
        storageObjectKeyValidator.validateRecordingKey(
                objectKey,
                session.getInstitute().getId(),
                session.getCourse().getId(),
                session.getBatch().getId(),
                session.getId());
        PresignedUploadUrlResponse upload = storageService.generatePresignedUploadUrl(objectKey, mimeType);

        session.setRecordingStatus(LiveClassRecordingStatus.PROCESSING);
        session.setRecordingProcessingStartedAt(Instant.now());
        session.setRecordingEstimatedAvailableAt(null);
        session.setRecordingProgressPercent(0);
        session.setRecordingStatusMessage("Recording upload initialized successfully.");
        session.setRecordingFailureReason(null);
        liveClassSessionRepository.save(session);
        log.info(
                "Prepared Jibri upload target sessionId={} roomName={} objectKey={} autoRecordingEnabled={} recordingStatus={}",
                session.getId(),
                session.getRoomName(),
                objectKey,
                session.isAutoRecordEnabled(),
                session.getRecordingStatus());

        return new RecordingUploadInitResponse(
                session.getId(),
                session.getRoomName(),
                storageService.getBucketName(),
                objectKey,
                mimeType,
                request.visibleToStudents() == null || request.visibleToStudents(),
                upload,
                STATUS_CALLBACK_PATH,
                FINALIZE_CALLBACK_PATH,
                InternalJitsiRequestValidator.API_KEY_HEADER);
    }

    @Override
    public RecordingStatusUpdateResponse updateRecordingStatus(RecordingStatusUpdateRequest request) {
        LiveClassSession session = resolveInternalSession(request.sessionId(), request.roomName());
        ensureManagedRecordingSupported(session);

        session.setRecordingStatus(request.status());
        session.setRecordingProcessingStartedAt(request.processingStartedAt());
        session.setRecordingEstimatedAvailableAt(request.estimatedAvailableAt());
        session.setRecordingProgressPercent(request.recordingProgressPercent());
        session.setRecordingStatusMessage(normalizeOptionalText(request.statusMessage()));
        session.setRecordingFailureReason(
                request.status() == LiveClassRecordingStatus.FAILED
                        ? normalizeOptionalText(request.failureReason())
                        : null);
        liveClassSessionRepository.save(session);
        log.info(
                "Recording status callback sessionId={} roomName={} status={} progress={} message={} failureReason={}",
                session.getId(),
                session.getRoomName(),
                session.getRecordingStatus(),
                session.getRecordingProgressPercent(),
                session.getRecordingStatusMessage(),
                session.getRecordingFailureReason());

        return toRecordingStatusUpdateResponse(session);
    }

    @Override
    public RecordingResponse finalizeRecording(RecordingFinalizedRequest request) {
        log.info(
                "Received internal recording finalize callback externalSessionId={} roomName={} objectKey={} metadataObjectKey={} storageProvider={}",
                request.sessionId(),
                request.roomName(),
                request.objectKey(),
                request.metadataObjectKey(),
                request.storageProvider());
        LiveClassSession session = resolveFinalizedSession(request);
        ensureManagedRecordingSupported(session);

        if (!StringUtils.hasText(request.objectKey())) {
            return markRecordingFinalizeFailed(session, request, "Recording object key is required");
        }

        String objectKey = request.objectKey().trim();
        if (objectKey.startsWith("institutes/")) {
            storageObjectKeyValidator.validateRecordingKey(
                    objectKey,
                    session.getInstitute().getId(),
                    session.getCourse().getId(),
                    session.getBatch().getId(),
                    session.getId());
        } else {
            log.warn(
                    "Recording finalize received legacy object key format without institute path sessionId={} roomName={} objectKey={}",
                    session.getId(),
                    session.getRoomName(),
                    objectKey);
        }
        StorageObjectMetadata metadata;
        try {
            metadata = storageService.headObject(objectKey);
        } catch (ResourceNotFoundException exception) {
            return markRecordingFinalizeFailed(session, request, exception.getMessage());
        }
        log.info(
                "Validated R2 recording object objectKey={} sizeBytes={} contentType={} eTag={}",
                objectKey,
                metadata.contentLength(),
                metadata.contentType(),
                metadata.eTag());
        validateMetadataObjectIfPresent(request.metadataObjectKey());

        Long sizeBytes = metadata.contentLength() != null ? metadata.contentLength() : request.fileSizeBytes();
        String mimeType = StringUtils.hasText(metadata.contentType()) ? metadata.contentType() : DEFAULT_RECORDING_MIME_TYPE;
        LiveClassRecording recording = resolveRecordingForUpdate(session, request.sessionId(), objectKey);

        applySessionMapping(recording, session);
        recording.setExternalSessionId(request.sessionId().trim());
        recording.setRoomName(session.getRoomName());
        recording.setStorageProvider(request.storageProvider());
        recording.setBucketName(storageService.getBucketName());
        recording.setObjectKey(objectKey);
        recording.setMetadataObjectKey(normalizeOptionalText(request.metadataObjectKey()));
        recording.setRecordingUrl(normalizeOptionalText(request.recordingUrl()));
        recording.setOriginalFileName(deriveFileName(objectKey, request.recordingUrl()));
        recording.setMimeType(mimeType);
        recording.setSizeBytes(sizeBytes);
        recording.setDurationSeconds(request.durationSeconds());
        recording.setChecksum(metadata.eTag());
        recording.setRecordingStartedAt(request.startedAt());
        recording.setRecordingEndedAt(request.endedAt());
        recording.setAvailableAt(Instant.now());
        recording.setProcessingStatus(LiveClassRecordingStatus.AVAILABLE);
        recording.setFailureReason(null);
        recording.setVisibleToStudents(true);

        LiveClassRecording savedRecording = liveClassRecordingRepository.save(recording);
        fileMetadataService.upsert(
                session.getInstitute().getId(),
                session.getCourse().getId(),
                session.getBatch().getId(),
                session.getHostTeacher().getId(),
                savedRecording.getOriginalFileName(),
                savedRecording.getObjectKey(),
                savedRecording.getMimeType(),
                savedRecording.getSizeBytes(),
                savedRecording.getAvailableAt());
        session.setRecordingStatus(LiveClassRecordingStatus.AVAILABLE);
        session.setRecordingEstimatedAvailableAt(null);
        session.setRecordingProgressPercent(100);
        session.setRecordingStatusMessage("Recording is available for playback.");
        session.setRecordingFailureReason(null);
        if (session.getRecordingProcessingStartedAt() == null) {
            session.setRecordingProcessingStartedAt(request.startedAt());
        }
        if (session.getActualStartAt() == null && request.startedAt() != null) {
            session.setActualStartAt(request.startedAt());
        }
        if (session.getActualEndAt() == null) {
            session.setActualEndAt(request.endedAt() != null ? request.endedAt() : Instant.now());
        }
        if (session.getStatus() != LiveClassStatus.CANCELLED) {
            session.setStatus(LiveClassStatus.COMPLETED);
        }
        liveClassSessionRepository.save(session);

        log.info(
                "Recording saved as AVAILABLE recordingId={} externalSessionId={} liveClassId={} instituteId={} courseId={} batchId={} teacherId={} roomName={} objectKey={} metadataObjectKey={} storageProvider={} sizeBytes={} mimeType={} visibleToStudents={}",
                savedRecording.getId(),
                savedRecording.getExternalSessionId(),
                session.getId(),
                savedRecording.getInstituteId(),
                savedRecording.getCourseId(),
                savedRecording.getBatchId(),
                savedRecording.getTeacherId(),
                savedRecording.getRoomName(),
                savedRecording.getObjectKey(),
                savedRecording.getMetadataObjectKey(),
                savedRecording.getStorageProvider(),
                savedRecording.getSizeBytes(),
                savedRecording.getMimeType(),
                savedRecording.isVisibleToStudents());
        if (savedRecording.isVisibleToStudents()) {
            emailNotificationService.notifyRecordingAvailable(
                    session,
                    savedRecording,
                    batchStudentRepository.findStudentsByBatchIdAndInstituteId(
                            savedRecording.getBatchId(),
                            savedRecording.getInstituteId()
                    )
            );
        }
        return liveClassMapper.toRecordingResponse(savedRecording);
    }

    @Override
    @Transactional(readOnly = true)
    public RecordingResponse getAuthorizedRecording(AuthenticatedUser currentUser, Long recordingId) {
        authorizationService.requireStudent(currentUser);
        List<Long> assignedBatchIds = getAssignedBatchIds(currentUser);
        if (assignedBatchIds.isEmpty()) {
            throw new ResourceNotFoundException("Recording not found");
        }
        LiveClassRecording recording = liveClassRecordingRepository.findVisibleToStudentById(
                        recordingId,
                        currentUser.instituteId(),
                        assignedBatchIds,
                        LiveClassRecordingStatus.AVAILABLE)
                .orElseThrow(() -> new ResourceNotFoundException("Recording not found"));
        return liveClassMapper.toRecordingResponse(recording);
    }

    @Override
    @Transactional(readOnly = true)
    public PlaybackUrlResponse generatePlaybackUrl(AuthenticatedUser currentUser, Long recordingId) {
        authorizationService.requireStudent(currentUser);
        List<Long> assignedBatchIds = getAssignedBatchIds(currentUser);
        if (assignedBatchIds.isEmpty()) {
            throw new ResourceNotFoundException("Recording not found");
        }
        LiveClassRecording recording = liveClassRecordingRepository.findVisibleToStudentById(
                        recordingId,
                        currentUser.instituteId(),
                        assignedBatchIds,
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
        List<Long> assignedBatchIds = getAssignedBatchIds(currentUser);
        if (assignedBatchIds.isEmpty()) {
            log.info(
                    "Student recording list studentId={} instituteId={} assignedBatchIds=[] batchId={} courseId={} count=0",
                    currentUser.id(),
                    currentUser.instituteId(),
                    batchId,
                    courseId);
            return List.of();
        }
        List<RecordingResponse> recordings = liveClassRecordingRepository.findVisibleToStudent(
                        currentUser.instituteId(),
                        assignedBatchIds,
                        LiveClassRecordingStatus.AVAILABLE,
                        batchId,
                        courseId)
                .stream()
                .map(liveClassMapper::toRecordingResponse)
                .toList();
        log.info(
                "Student recording list studentId={} instituteId={} assignedBatchIds={} batchId={} courseId={} count={}",
                currentUser.id(),
                currentUser.instituteId(),
                assignedBatchIds,
                batchId,
                courseId,
                recordings.size());
        return recordings;
    }

    @Override
    @Transactional(readOnly = true)
    public RecordingResponse getSessionRecording(Long instituteId, Long sessionId) {
        return liveClassRecordingRepository.findBySessionIdAndInstituteId(sessionId, instituteId)
                .map(liveClassMapper::toRecordingResponse)
                .orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public RecordingDebugResponse getRecordingDebug(String sessionId) {
        LiveClassRecording recording = liveClassRecordingRepository.findByExternalSessionId(sessionId)
                .or(() -> parseLong(sessionId).flatMap(liveClassRecordingRepository::findByLiveClassId))
                .orElseThrow(() -> new ResourceNotFoundException("Recording not found"));
        return new RecordingDebugResponse(
                recording.getExternalSessionId(),
                recording.getId(),
                recording.getLiveClassId(),
                recording.getInstituteId(),
                recording.getCourseId(),
                recording.getBatchId(),
                recording.getTeacherId(),
                recording.getRoomName(),
                recording.getProcessingStatus(),
                recording.isVisibleToStudents(),
                recording.getObjectKey(),
                recording.getMetadataObjectKey(),
                recording.getRecordingUrl(),
                recording.getAvailableAt(),
                recording.getCreatedAt(),
                recording.getUpdatedAt());
    }

    private LiveClassSession resolveInternalSession(Long sessionId, String roomName) {
        LiveClassSession session = liveClassSessionRepository.findByRoomName(roomName)
                .orElseThrow(() -> new ResourceNotFoundException("Live class session not found for room"));
        if (!session.getId().equals(sessionId)) {
            throw new ResourceNotFoundException("Live class session not found for recording callback");
        }
        return session;
    }

    private LiveClassSession resolveFinalizedSession(RecordingFinalizedRequest request) {
        LiveClassSession session = liveClassSessionRepository.findByRoomName(request.roomName())
                .or(() -> parseDeterministicLiveClassId(request.roomName())
                        .flatMap(liveClassSessionRepository::findDetailedById))
                .orElseThrow(() -> new ResourceNotFoundException("Live class session not found for room"));
        log.info(
                "Resolved recording finalize roomName={} to liveClassId={} instituteId={} courseId={} batchId={} teacherId={}",
                request.roomName(),
                session.getId(),
                session.getInstitute().getId(),
                session.getCourse().getId(),
                session.getBatch().getId(),
                session.getHostTeacher().getId());
        return session;
    }

    private Optional<Long> parseDeterministicLiveClassId(String roomName) {
        if (!StringUtils.hasText(roomName)) {
            return Optional.empty();
        }
        String normalized = roomName.trim();
        if (!normalized.startsWith("liveclass-")) {
            return Optional.empty();
        }
        try {
            return Optional.of(Long.parseLong(normalized.substring("liveclass-".length())));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private Optional<Long> parseLong(String value) {
        if (!StringUtils.hasText(value)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Long.parseLong(value.trim()));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private void ensureManagedRecordingSupported(LiveClassSession session) {
        if (!jitsiRecordingSupportService.isManagedRecordingSupported(session.getJitsiDomain())) {
            throw new BusinessRuleException(jitsiRecordingSupportService.getUnsupportedRecordingReason(session.getJitsiDomain()));
        }
    }

    private LiveClassRecording resolveRecordingForUpdate(
            LiveClassSession session,
            String externalSessionId,
            String objectKey) {
        if (StringUtils.hasText(externalSessionId)) {
            Optional<LiveClassRecording> existingByExternalSession =
                    liveClassRecordingRepository.findByExternalSessionId(externalSessionId.trim());
            if (existingByExternalSession.isPresent()) {
                LiveClassRecording recording = existingByExternalSession.get();
                if (!recording.getSession().getId().equals(session.getId())) {
                    throw new ConflictException("Recording session id already belongs to another live class");
                }
                return recording;
            }
        }

        if (StringUtils.hasText(objectKey)) {
            Optional<LiveClassRecording> existingByObjectKey =
                    liveClassRecordingRepository.findByObjectKey(objectKey.trim());
            if (existingByObjectKey.isPresent()) {
                LiveClassRecording recording = existingByObjectKey.get();
                if (!recording.getSession().getId().equals(session.getId())) {
                    throw new ConflictException("Recording object key already belongs to another live class");
                }
                return recording;
            }
        }

        return liveClassRecordingRepository.findBySessionIdAndInstituteId(
                        session.getId(),
                        session.getInstitute().getId())
                .orElseGet(() -> LiveClassRecording.builder()
                        .session(session)
                        .build());
    }

    private RecordingResponse markRecordingFinalizeFailed(
            LiveClassSession session,
            RecordingFinalizedRequest request,
            String failureReason) {
        LiveClassRecording recording = resolveRecordingForUpdate(session, request.sessionId(), request.objectKey());
        applySessionMapping(recording, session);
        recording.setExternalSessionId(request.sessionId().trim());
        recording.setRoomName(session.getRoomName());
        recording.setStorageProvider(request.storageProvider());
        recording.setBucketName(storageService.getBucketName());
        recording.setObjectKey(normalizeOptionalText(request.objectKey()));
        recording.setMetadataObjectKey(normalizeOptionalText(request.metadataObjectKey()));
        recording.setRecordingUrl(normalizeOptionalText(request.recordingUrl()));
        recording.setOriginalFileName(deriveFileName(request.objectKey(), request.recordingUrl()));
        recording.setMimeType(null);
        recording.setSizeBytes(request.fileSizeBytes());
        recording.setDurationSeconds(request.durationSeconds());
        recording.setChecksum(null);
        recording.setRecordingStartedAt(request.startedAt());
        recording.setRecordingEndedAt(request.endedAt());
        recording.setAvailableAt(null);
        recording.setProcessingStatus(LiveClassRecordingStatus.FAILED);
        recording.setFailureReason(failureReason);
        recording.setVisibleToStudents(false);
        LiveClassRecording savedRecording = liveClassRecordingRepository.save(recording);

        session.setRecordingStatus(LiveClassRecordingStatus.FAILED);
        session.setRecordingEstimatedAvailableAt(null);
        session.setRecordingProgressPercent(null);
        session.setRecordingStatusMessage("Recording finalization failed.");
        session.setRecordingFailureReason(failureReason);
        liveClassSessionRepository.save(session);

        log.warn(
                "Failed to finalize live class recording sessionId={} roomName={} externalSessionId={} reason={}",
                session.getId(),
                session.getRoomName(),
                request.sessionId(),
                failureReason);
        return liveClassMapper.toRecordingResponse(savedRecording);
    }

    private void applySessionMapping(LiveClassRecording recording, LiveClassSession session) {
        recording.setSession(session);
        recording.setLiveClassId(session.getId());
        recording.setInstituteId(session.getInstitute().getId());
        recording.setCourseId(session.getCourse().getId());
        recording.setBatchId(session.getBatch().getId());
        recording.setTeacherId(session.getHostTeacher().getId());
    }

    private List<Long> getAssignedBatchIds(AuthenticatedUser currentUser) {
        return batchStudentRepository.findAssignedBatchIds(currentUser.id(), currentUser.instituteId());
    }

    private void validateMetadataObjectIfPresent(String metadataObjectKey) {
        if (!StringUtils.hasText(metadataObjectKey)) {
            return;
        }
        try {
            StorageObjectMetadata metadata = storageService.headObject(metadataObjectKey.trim());
            log.info(
                    "Validated R2 recording metadata object metadataObjectKey={} sizeBytes={} contentType={}",
                    metadataObjectKey.trim(),
                    metadata.contentLength(),
                    metadata.contentType());
        } catch (ResourceNotFoundException exception) {
            log.warn("Recording metadata object not found metadataObjectKey={}", metadataObjectKey);
        }
    }

    private RecordingStatusUpdateResponse toRecordingStatusUpdateResponse(LiveClassSession session) {
        Long etaSeconds = null;
        if (session.getRecordingEstimatedAvailableAt() != null) {
            etaSeconds = Math.max(0, Duration.between(Instant.now(), session.getRecordingEstimatedAvailableAt()).getSeconds());
        }
        return new RecordingStatusUpdateResponse(
                session.getId(),
                session.getRoomName(),
                session.getRecordingStatus(),
                session.getRecordingProcessingStartedAt(),
                session.getRecordingEstimatedAvailableAt(),
                etaSeconds,
                session.getRecordingProgressPercent(),
                session.getRecordingStatusMessage(),
                session.getRecordingFailureReason());
    }

    private String deriveFileName(String objectKey, String recordingUrl) {
        String source = StringUtils.hasText(objectKey) ? objectKey : recordingUrl;
        if (!StringUtils.hasText(source)) {
            return "recording.mp4";
        }
        String normalized = source.trim();
        int queryIndex = normalized.indexOf('?');
        if (queryIndex >= 0) {
            normalized = normalized.substring(0, queryIndex);
        }
        int separatorIndex = Math.max(normalized.lastIndexOf('/'), normalized.lastIndexOf('\\'));
        String fileName = separatorIndex >= 0 ? normalized.substring(separatorIndex + 1) : normalized;
        return StringUtils.hasText(fileName) ? fileName : "recording.mp4";
    }

    private String normalizeOptionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
