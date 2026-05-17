package com.example.lms.academic.liveclass.service;

import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.batch.repository.BatchStudentRepository;
import com.example.lms.academic.batch.repository.BatchTeacherRepository;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.academic.liveclass.config.JitsiProperties;
import com.example.lms.academic.liveclass.dto.CreateLiveClassRequest;
import com.example.lms.academic.liveclass.dto.EndLiveClassRequest;
import com.example.lms.academic.liveclass.dto.JitsiJoinPayloadResponse;
import com.example.lms.academic.liveclass.dto.LiveClassDetailResponse;
import com.example.lms.academic.liveclass.dto.LiveClassSummaryResponse;
import com.example.lms.academic.liveclass.dto.RecordingEventRequest;
import com.example.lms.academic.liveclass.entity.LiveClassSession;
import com.example.lms.academic.liveclass.enums.LiveClassProvider;
import com.example.lms.academic.liveclass.enums.LiveClassRecordingEventType;
import com.example.lms.academic.liveclass.enums.LiveClassRecordingStatus;
import com.example.lms.academic.liveclass.enums.LiveClassStatus;
import com.example.lms.academic.liveclass.mapper.LiveClassMapper;
import com.example.lms.academic.liveclass.repository.LiveClassSessionRepository;
import com.example.lms.common.enums.RoleType;
import com.example.lms.common.exception.BadRequestException;
import com.example.lms.common.exception.BusinessRuleException;
import com.example.lms.notification.email.EmailNotificationService;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.user.entity.User;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class LiveClassSessionServiceImpl implements LiveClassSessionService {

    private final LiveClassSessionRepository liveClassSessionRepository;
    private final LiveClassAuthorizationService authorizationService;
    private final LiveClassRecordingService liveClassRecordingService;
    private final LiveClassAttendanceService liveClassAttendanceService;
    private final JitsiMeetingService jitsiMeetingService;
    private final LiveClassMapper liveClassMapper;
    private final JitsiProperties jitsiProperties;
    private final JitsiRecordingSupportService jitsiRecordingSupportService;
    private final BatchStudentRepository batchStudentRepository;
    private final BatchTeacherRepository batchTeacherRepository;
    private final EmailNotificationService emailNotificationService;

    @Override
    public LiveClassDetailResponse createLiveClass(AuthenticatedUser currentUser, CreateLiveClassRequest request) {
        authorizationService.requireInstituteAdmin(currentUser);
        log.info(
                "Creating live class instituteId={} courseId={} batchId={} hostTeacherId={} scheduledStartAt={} scheduledEndAt={} autoRecordingEnabled={} attendanceRequired={}",
                currentUser.instituteId(),
                request.courseId(),
                request.batchId(),
                request.hostTeacherId(),
                request.scheduledStartAt(),
                request.scheduledEndAt(),
                request.autoRecordEnabled(),
                request.attendanceRequired());
        Course course = authorizationService.getCourse(currentUser.instituteId(), request.courseId());
        Batch batch = authorizationService.getBatch(currentUser.instituteId(), request.batchId());
        authorizationService.validateBatchCourseMapping(batch, course);

        User hostTeacher = authorizationService.getTeacher(currentUser.instituteId(), request.hostTeacherId());
        authorizationService.validateTeacherAssignedToBatch(batch.getId(), hostTeacher.getId(), currentUser.instituteId());
        User admin = authorizationService.getInstituteOperator(
                currentUser.instituteId(),
                currentUser.id(),
                currentUser.role());
        boolean autoRecordEnabled = resolveAutoRecordEnabled(request);

        String provisionalRoomName = generateUniqueProvisionalRoomName(batch.getInstitute().getId(), batch.getId());
        LiveClassSession session = LiveClassSession.builder()
                .institute(batch.getInstitute())
                .course(course)
                .batch(batch)
                .hostTeacher(hostTeacher)
                .createdByAdmin(admin)
                .title(request.title().trim())
                .description(normalizeOptionalText(request.description()))
                .provider(LiveClassProvider.JITSI)
                .jitsiDomain(jitsiProperties.getDomain())
                .roomName(provisionalRoomName)
                .scheduledStartAt(request.scheduledStartAt())
                .scheduledEndAt(request.scheduledEndAt())
                .status(LiveClassStatus.SCHEDULED)
                .recordingStatus(LiveClassRecordingStatus.NOT_STARTED)
                .autoRecordEnabled(autoRecordEnabled)
                .attendanceRequired(request.attendanceRequired() == null || request.attendanceRequired())
                .build();

        LiveClassSession savedSession = liveClassSessionRepository.save(session);
        savedSession.setRoomName(generateDeterministicRoomName(savedSession.getId()));
        savedSession = liveClassSessionRepository.save(savedSession);
        log.info(
                "Created live class sessionId={} instituteId={} batchId={} courseId={} hostTeacherId={} roomName={} autoRecordingEnabled={} recordingStatus={}",
                savedSession.getId(),
                currentUser.instituteId(),
                batch.getId(),
                course.getId(),
                hostTeacher.getId(),
                savedSession.getRoomName(),
                savedSession.isAutoRecordEnabled(),
                savedSession.getRecordingStatus());
        notifyLiveClassScheduled(savedSession, hostTeacher);
        return liveClassMapper.toDetailResponse(savedSession, null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LiveClassSummaryResponse> listInstituteLiveClasses(
            AuthenticatedUser currentUser,
            Long batchId,
            Long courseId,
            LiveClassStatus status) {
        authorizationService.requireInstituteAdmin(currentUser);
        validateFilters(currentUser.instituteId(), batchId, courseId, currentUser, null);
        return liveClassSessionRepository.findInstituteSessions(currentUser.instituteId(), batchId, courseId, status)
                .stream()
                .map(liveClassMapper::toSummaryResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LiveClassDetailResponse getInstituteLiveClass(AuthenticatedUser currentUser, Long sessionId) {
        authorizationService.requireInstituteAdmin(currentUser);
        LiveClassSession session = authorizationService.getInstituteSession(currentUser.instituteId(), sessionId);
        return liveClassMapper.toDetailResponse(
                session,
                liveClassRecordingService.getSessionRecording(currentUser.instituteId(), sessionId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<LiveClassSummaryResponse> listTeacherLiveClasses(
            AuthenticatedUser currentUser,
            Long batchId,
            Long courseId,
            LiveClassStatus status) {
        authorizationService.requireTeacher(currentUser);
        validateFilters(currentUser.instituteId(), batchId, courseId, currentUser, RoleType.TEACHER);
        return liveClassSessionRepository.findTeacherSessions(
                        currentUser.instituteId(),
                        currentUser.id(),
                        batchId,
                        courseId,
                        status)
                .stream()
                .map(liveClassMapper::toSummaryResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LiveClassDetailResponse getTeacherLiveClass(AuthenticatedUser currentUser, Long sessionId) {
        authorizationService.requireTeacher(currentUser);
        LiveClassSession session = authorizationService.getTeacherSession(currentUser, sessionId);
        return liveClassMapper.toDetailResponse(
                session,
                liveClassRecordingService.getSessionRecording(currentUser.instituteId(), sessionId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<LiveClassSummaryResponse> listStudentLiveClasses(
            AuthenticatedUser currentUser,
            Long batchId,
            Long courseId,
            LiveClassStatus status) {
        authorizationService.requireStudent(currentUser);
        validateFilters(currentUser.instituteId(), batchId, courseId, currentUser, RoleType.STUDENT);
        return liveClassSessionRepository.findStudentSessions(
                        currentUser.instituteId(),
                        currentUser.id(),
                        batchId,
                        courseId,
                        status)
                .stream()
                .map(liveClassMapper::toSummaryResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LiveClassDetailResponse getStudentLiveClass(AuthenticatedUser currentUser, Long sessionId) {
        authorizationService.requireStudent(currentUser);
        LiveClassSession session = authorizationService.getStudentSession(currentUser, sessionId);
        return liveClassMapper.toDetailResponse(
                session,
                liveClassRecordingService.getSessionRecording(currentUser.instituteId(), sessionId));
    }

    @Override
    public LiveClassDetailResponse startSession(AuthenticatedUser currentUser, Long sessionId) {
        authorizationService.requireTeacher(currentUser);
        LiveClassSession session = authorizationService.getTeacherSession(currentUser, sessionId);
        if (session.getStatus() == LiveClassStatus.COMPLETED || session.getStatus() == LiveClassStatus.CANCELLED || session.getStatus() == LiveClassStatus.FAILED) {
            throw new BusinessRuleException("Live class cannot be started in its current state");
        }
        if (session.getActualStartAt() == null) {
            session.setActualStartAt(Instant.now());
        }
        session.setStatus(LiveClassStatus.LIVE);
        if (session.getRecordingStatus() == null || session.getRecordingStatus() == LiveClassRecordingStatus.FAILED) {
            session.setRecordingStatus(LiveClassRecordingStatus.NOT_STARTED);
        }
        if (session.isAutoRecordEnabled() && session.getRecordingStatus() == LiveClassRecordingStatus.NOT_STARTED) {
            session.setRecordingStatusMessage("Auto recording is requested. Frontend must start Jitsi/Jibri recording when the teacher joins.");
            session.setRecordingFailureReason(null);
        }
        LiveClassSession savedSession = liveClassSessionRepository.save(session);
        log.info(
                "Started live class sessionId={} teacherId={} roomName={} autoRecordingEnabled={} recordingStatus={} serverSideRecordingTriggerSupported=false actualStartAt={}",
                savedSession.getId(),
                currentUser.id(),
                savedSession.getRoomName(),
                savedSession.isAutoRecordEnabled(),
                savedSession.getRecordingStatus(),
                savedSession.getActualStartAt());
        return liveClassMapper.toDetailResponse(
                savedSession,
                liveClassRecordingService.getSessionRecording(currentUser.instituteId(), sessionId));
    }

    @Override
    public LiveClassDetailResponse endSession(AuthenticatedUser currentUser, Long sessionId, EndLiveClassRequest request) {
        LiveClassSession session = resolveEndableSession(currentUser, sessionId);
        if (session.getStatus() == LiveClassStatus.CANCELLED || session.getStatus() == LiveClassStatus.FAILED) {
            throw new BusinessRuleException("Live class cannot be ended in its current state");
        }
        if (session.getActualStartAt() == null) {
            session.setActualStartAt(Instant.now());
        }
        if (session.getActualEndAt() == null) {
            session.setActualEndAt(Instant.now());
        }
        session.setStatus(LiveClassStatus.COMPLETED);
        liveClassSessionRepository.save(session);
        liveClassRecordingService.markRecordingProcessing(session);
        liveClassAttendanceService.reconcileOpenAttendances(session.getId(), session.getActualEndAt());
        if (request != null && StringUtils.hasText(request.reason())) {
            log.info("Ended live class sessionId={} actorId={} roomName={} recordingStatus={} reason={}",
                    session.getId(), currentUser.id(), session.getRoomName(), session.getRecordingStatus(), request.reason().trim());
        } else {
            log.info("Ended live class sessionId={} actorId={} roomName={} recordingStatus={}",
                    session.getId(), currentUser.id(), session.getRoomName(), session.getRecordingStatus());
        }
        return liveClassMapper.toDetailResponse(
                session,
                liveClassRecordingService.getSessionRecording(session.getInstitute().getId(), sessionId));
    }

    @Override
    public LiveClassDetailResponse recordTeacherRecordingEvent(
            AuthenticatedUser currentUser,
            Long sessionId,
            RecordingEventRequest request) {
        authorizationService.requireTeacher(currentUser);
        LiveClassSession session = authorizationService.getTeacherSession(currentUser, sessionId);
        validateRecordingEventRoom(session, request);

        LiveClassRecordingStatus previousStatus = session.getRecordingStatus();
        applyRecordingEvent(session, request);
        LiveClassSession savedSession = liveClassSessionRepository.save(session);
        log.info(
                "Teacher recording event received eventType={} sessionId={} externalSessionId={} teacherId={} roomName={} statusTransition={} -> {}",
                request.eventType(),
                savedSession.getId(),
                normalizeOptionalText(request.sessionId()),
                currentUser.id(),
                savedSession.getRoomName(),
                previousStatus,
                savedSession.getRecordingStatus());

        return liveClassMapper.toDetailResponse(
                savedSession,
                liveClassRecordingService.getSessionRecording(currentUser.instituteId(), sessionId));
    }

    @Override
    public LiveClassDetailResponse cancelSession(AuthenticatedUser currentUser, Long sessionId) {
        authorizationService.requireInstituteAdmin(currentUser);
        LiveClassSession session = authorizationService.getInstituteSession(currentUser.instituteId(), sessionId);
        if (session.getStatus() != LiveClassStatus.SCHEDULED) {
            throw new BusinessRuleException("Only scheduled live classes can be cancelled");
        }
        session.setStatus(LiveClassStatus.CANCELLED);
        session.setRecordingStatus(LiveClassRecordingStatus.NOT_STARTED);
        LiveClassSession savedSession = liveClassSessionRepository.save(session);
        log.info("Cancelled live class sessionId={} adminId={}", sessionId, currentUser.id());
        notifyLiveClassCancelled(savedSession);
        return liveClassMapper.toDetailResponse(
                savedSession,
                liveClassRecordingService.getSessionRecording(currentUser.instituteId(), sessionId));
    }

    @Override
    @Transactional(readOnly = true)
    public JitsiJoinPayloadResponse getTeacherMeetingPayload(AuthenticatedUser currentUser, Long sessionId) {
        authorizationService.requireTeacher(currentUser);
        LiveClassSession session = authorizationService.getTeacherSession(currentUser, sessionId);
        ensureMeetingAccessibleForTeacher(session);
        User teacher = authorizationService.getTeacher(currentUser.instituteId(), currentUser.id());
        JitsiJoinPayloadResponse payload = jitsiMeetingService.buildTeacherPayload(session, teacher);
        log.info(
                "Generated teacher Jitsi payload sessionId={} teacherId={} roomName={} autoRecordingEnabled={} recordingStatus={} returnUrl={}",
                session.getId(),
                currentUser.id(),
                payload.roomName(),
                payload.autoRecordingEnabled(),
                payload.recordingStatus(),
                payload.returnUrl());
        return payload;
    }

    @Override
    @Transactional(readOnly = true)
    public JitsiJoinPayloadResponse getStudentMeetingPayload(AuthenticatedUser currentUser, Long sessionId) {
        authorizationService.requireStudent(currentUser);
        LiveClassSession session = authorizationService.getStudentSession(currentUser, sessionId);
        ensureMeetingJoinableForStudent(session);
        User student = authorizationService.getStudent(currentUser.instituteId(), currentUser.id());
        JitsiJoinPayloadResponse payload = jitsiMeetingService.buildStudentPayload(session, student);
        log.info(
                "Generated student Jitsi payload sessionId={} studentId={} roomName={} autoRecordingEnabled={} recordingStatus={} returnUrl={}",
                session.getId(),
                currentUser.id(),
                payload.roomName(),
                payload.autoRecordingEnabled(),
                payload.recordingStatus(),
                payload.returnUrl());
        return payload;
    }

    private void validateRecordingEventRoom(LiveClassSession session, RecordingEventRequest request) {
        String roomName = request.roomName().trim();
        if (!session.getRoomName().equals(roomName)) {
            throw new BadRequestException("Recording event roomName does not match live class roomName");
        }
    }

    private void applyRecordingEvent(LiveClassSession session, RecordingEventRequest request) {
        if (session.getStatus() == LiveClassStatus.CANCELLED || session.getStatus() == LiveClassStatus.FAILED) {
            throw new BusinessRuleException("Recording event cannot be recorded for this live class state");
        }

        LiveClassRecordingEventType eventType = request.eventType();
        if (eventType == LiveClassRecordingEventType.RECORDING_STARTED) {
            if (session.getActualStartAt() == null) {
                session.setActualStartAt(Instant.now());
            }
            if (session.getStatus() == LiveClassStatus.SCHEDULED) {
                session.setStatus(LiveClassStatus.LIVE);
            }
            session.setRecordingStatus(LiveClassRecordingStatus.RECORDING);
            session.setRecordingProcessingStartedAt(null);
            session.setRecordingEstimatedAvailableAt(null);
            session.setRecordingProgressPercent(null);
            session.setRecordingStatusMessage("Jibri recording started.");
            session.setRecordingFailureReason(null);
            log.info(
                    "Teacher recording started event received sessionId={} externalSessionId={} roomName={}",
                    session.getId(),
                    normalizeOptionalText(request.sessionId()),
                    session.getRoomName());
            return;
        }

        if (eventType == LiveClassRecordingEventType.RECORDING_STOPPED) {
            if (session.getActualEndAt() == null && session.getStatus() == LiveClassStatus.COMPLETED) {
                session.setActualEndAt(Instant.now());
            }
            session.setRecordingStatus(LiveClassRecordingStatus.PROCESSING);
            session.setRecordingProcessingStartedAt(Instant.now());
            session.setRecordingEstimatedAvailableAt(null);
            session.setRecordingProgressPercent(0);
            session.setRecordingStatusMessage("Jibri recording stopped. Waiting for upload and finalization.");
            session.setRecordingFailureReason(null);
            return;
        }

        session.setRecordingStatus(LiveClassRecordingStatus.FAILED);
        session.setRecordingEstimatedAvailableAt(null);
        session.setRecordingProgressPercent(null);
        session.setRecordingStatusMessage("Jibri recording failed.");
        session.setRecordingFailureReason("Jibri recording failed before finalization.");
    }

    private LiveClassSession resolveEndableSession(AuthenticatedUser currentUser, Long sessionId) {
        return switch (currentUser.role()) {
            case INSTITUTE_ADMIN, MANAGER -> {
                authorizationService.requireInstituteAdmin(currentUser);
                yield authorizationService.getInstituteSession(currentUser.instituteId(), sessionId);
            }
            case TEACHER -> {
                authorizationService.requireTeacher(currentUser);
                yield authorizationService.getTeacherSession(currentUser, sessionId);
            }
            default -> throw new BusinessRuleException("Only institute admins, managers, or assigned teachers can end live classes");
        };
    }

    private boolean resolveAutoRecordEnabled(CreateLiveClassRequest request) {
        if (request.autoRecordEnabled() == null) {
            return jitsiRecordingSupportService.isManagedRecordingSupported(jitsiProperties.getDomain());
        }

        if (request.autoRecordEnabled() && !jitsiRecordingSupportService.isManagedRecordingSupported(jitsiProperties.getDomain())) {
            throw new BusinessRuleException(jitsiRecordingSupportService.getUnsupportedRecordingReason(jitsiProperties.getDomain()));
        }

        return request.autoRecordEnabled();
    }

    private void ensureMeetingAccessibleForTeacher(LiveClassSession session) {
        if (session.getStatus() == LiveClassStatus.CANCELLED
                || session.getStatus() == LiveClassStatus.COMPLETED
                || session.getStatus() == LiveClassStatus.FAILED) {
            throw new BusinessRuleException("Meeting payload is not available for this live class");
        }
    }

    private void ensureMeetingJoinableForStudent(LiveClassSession session) {
        if (session.getStatus() != LiveClassStatus.SCHEDULED && session.getStatus() != LiveClassStatus.LIVE) {
            throw new BusinessRuleException("Students can only join scheduled or live sessions");
        }
    }

    private void validateFilters(
            Long instituteId,
            Long batchId,
            Long courseId,
            AuthenticatedUser currentUser,
            RoleType viewerRole) {
        Batch batch = null;
        if (courseId != null) {
            authorizationService.getCourse(instituteId, courseId);
        }
        if (batchId != null) {
            batch = authorizationService.getBatch(instituteId, batchId);
            if (viewerRole == RoleType.TEACHER) {
                authorizationService.validateTeacherAssignedToBatch(batchId, currentUser.id(), instituteId);
            } else if (viewerRole == RoleType.STUDENT) {
                authorizationService.validateStudentAssignedToBatch(batchId, currentUser.id(), instituteId);
            }
        }
        if (batch != null && courseId != null) {
            authorizationService.validateBatchCourseMapping(batch, authorizationService.getCourse(instituteId, courseId));
        }
    }

    private String generateUniqueProvisionalRoomName(Long instituteId, Long batchId) {
        for (int attempt = 0; attempt < 5; attempt++) {
            String roomName = jitsiMeetingService.generateRoomName(instituteId, batchId);
            if (!liveClassSessionRepository.existsByRoomName(roomName)) {
                return roomName;
            }
        }
        throw new IllegalStateException("Unable to generate a unique Jitsi room name");
    }

    private String generateDeterministicRoomName(Long liveClassId) {
        String roomName = "liveclass-%d".formatted(liveClassId);
        if (liveClassSessionRepository.existsByRoomName(roomName)) {
            throw new IllegalStateException("Unable to generate deterministic Jitsi room name");
        }
        return roomName;
    }

    private String normalizeOptionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private void notifyLiveClassScheduled(LiveClassSession session, User hostTeacher) {
        Long instituteId = session.getInstitute().getId();
        Long batchId = session.getBatch().getId();
        List<User> students = batchStudentRepository.findStudentsByBatchIdAndInstituteId(batchId, instituteId);
        List<User> teachers = teachersIncludingHost(batchId, instituteId, hostTeacher);
        emailNotificationService.notifyLiveClassScheduled(session, students, teachers);
    }

    private void notifyLiveClassCancelled(LiveClassSession session) {
        Long instituteId = session.getInstitute().getId();
        Long batchId = session.getBatch().getId();
        List<User> students = batchStudentRepository.findStudentsByBatchIdAndInstituteId(batchId, instituteId);
        List<User> teachers = teachersIncludingHost(batchId, instituteId, session.getHostTeacher());
        emailNotificationService.notifyLiveClassCancelled(session, students, teachers);
    }

    private List<User> teachersIncludingHost(Long batchId, Long instituteId, User hostTeacher) {
        List<User> teachers = new ArrayList<>(batchTeacherRepository.findTeachersByBatchIdAndInstituteId(batchId, instituteId));
        if (hostTeacher != null && teachers.stream().noneMatch(teacher -> Objects.equals(teacher.getId(), hostTeacher.getId()))) {
            teachers.add(hostTeacher);
        }
        return teachers;
    }
}
