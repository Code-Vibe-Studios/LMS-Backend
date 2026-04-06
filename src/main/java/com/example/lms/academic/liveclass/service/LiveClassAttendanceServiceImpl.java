package com.example.lms.academic.liveclass.service;

import com.example.lms.academic.liveclass.dto.AttendanceExportFile;
import com.example.lms.academic.liveclass.dto.ParticipantEventRequest;
import com.example.lms.academic.liveclass.entity.LiveClassAttendance;
import com.example.lms.academic.liveclass.entity.LiveClassParticipantEvent;
import com.example.lms.academic.liveclass.entity.LiveClassSession;
import com.example.lms.academic.liveclass.enums.LiveClassParticipantEventSource;
import com.example.lms.academic.liveclass.enums.LiveClassParticipantEventType;
import com.example.lms.academic.liveclass.enums.LiveClassStatus;
import com.example.lms.academic.liveclass.repository.LiveClassAttendanceRepository;
import com.example.lms.academic.liveclass.repository.LiveClassParticipantEventRepository;
import com.example.lms.common.enums.RoleType;
import com.example.lms.common.exception.BusinessRuleException;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.user.entity.User;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class LiveClassAttendanceServiceImpl implements LiveClassAttendanceService {

    private static final DateTimeFormatter EXCEL_DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private final LiveClassAuthorizationService authorizationService;
    private final LiveClassAttendanceRepository liveClassAttendanceRepository;
    private final LiveClassParticipantEventRepository liveClassParticipantEventRepository;

    @Override
    public void recordJoin(AuthenticatedUser currentUser, Long sessionId) {
        authorizationService.requireStudent(currentUser);
        LiveClassSession session = authorizationService.getStudentSession(currentUser, sessionId);
        ensureJoinable(session);
        User student = authorizationService.getStudent(currentUser.instituteId(), currentUser.id());
        recordJoinForUser(session, student, RoleType.STUDENT, resolveEventTime(null), LiveClassParticipantEventSource.LMS);
    }

    @Override
    public void recordLeave(AuthenticatedUser currentUser, Long sessionId) {
        authorizationService.requireStudent(currentUser);
        LiveClassSession session = authorizationService.getStudentSession(currentUser, sessionId);
        User student = authorizationService.getStudent(currentUser.instituteId(), currentUser.id());
        recordLeaveForUser(session, student, RoleType.STUDENT, resolveEventTime(null), LiveClassParticipantEventSource.LMS);
    }

    @Override
    public void recordParticipantEvent(AuthenticatedUser currentUser, Long sessionId, ParticipantEventRequest request) {
        authorizationService.requireTeacher(currentUser);
        LiveClassSession session = authorizationService.getTeacherSession(currentUser, sessionId);

        RoleType role = request.role() == null ? RoleType.TEACHER : request.role();
        Long userId = request.userId() == null ? currentUser.id() : request.userId();
        Instant eventAt = resolveEventTime(request.eventAt());

        switch (role) {
            case STUDENT -> {
                User student = authorizationService.getStudent(session.getInstitute().getId(), userId);
                authorizationService.validateStudentAssignedToBatch(
                        session.getBatch().getId(),
                        student.getId(),
                        session.getInstitute().getId());
                if (request.eventType() == LiveClassParticipantEventType.JOIN) {
                    recordJoinForUser(session, student, RoleType.STUDENT, eventAt, LiveClassParticipantEventSource.LMS);
                } else {
                    recordLeaveForUser(session, student, RoleType.STUDENT, eventAt, LiveClassParticipantEventSource.LMS);
                }
            }
            case TEACHER, INSTITUTE_ADMIN -> {
                User participant = authorizationService.getTeacherOrAdmin(session.getInstitute().getId(), userId, role);
                if (role == RoleType.TEACHER) {
                    authorizationService.validateTeacherAssignedToBatch(
                            session.getBatch().getId(),
                            participant.getId(),
                            session.getInstitute().getId());
                }
                saveParticipantEvent(session, participant, role, request.eventType(), eventAt, LiveClassParticipantEventSource.LMS);
            }
            default -> throw new BusinessRuleException("Unsupported live class participant role");
        }
    }

    @Override
    public void reconcileOpenAttendances(Long sessionId, Instant sessionEndedAt) {
        if (sessionEndedAt == null) {
            return;
        }

        List<LiveClassParticipantEvent> events = liveClassParticipantEventRepository.findAllBySession_IdOrderByUser_IdAscEventAtAsc(sessionId);
        Map<Long, Instant> openJoinByUserId = new LinkedHashMap<>();

        for (LiveClassParticipantEvent event : events) {
            if (event.getRole() != RoleType.STUDENT) {
                continue;
            }
            Long userId = event.getUser().getId();
            if (event.getEventType() == LiveClassParticipantEventType.JOIN) {
                openJoinByUserId.putIfAbsent(userId, event.getEventAt());
            } else {
                openJoinByUserId.remove(userId);
            }
        }

        if (openJoinByUserId.isEmpty()) {
            return;
        }

        List<LiveClassParticipantEvent> reconciledEvents = new ArrayList<>();
        for (Map.Entry<Long, Instant> entry : openJoinByUserId.entrySet()) {
            LiveClassAttendance attendance = liveClassAttendanceRepository.findBySession_IdAndStudent_Id(sessionId, entry.getKey())
                    .orElse(null);
            if (attendance == null) {
                continue;
            }

            Instant openJoinAt = entry.getValue();
            if (!sessionEndedAt.isBefore(openJoinAt)) {
                attendance.setTotalMinutes(attendance.getTotalMinutes() + Duration.between(openJoinAt, sessionEndedAt).toMinutes());
            }
            attendance.setLastLeaveAt(sessionEndedAt);
            attendance.setPresentFlag(attendance.isPresentFlag() || attendance.getJoinCount() > 0);
            liveClassAttendanceRepository.save(attendance);

            reconciledEvents.add(LiveClassParticipantEvent.builder()
                    .session(attendance.getSession())
                    .user(attendance.getStudent())
                    .role(RoleType.STUDENT)
                    .eventType(LiveClassParticipantEventType.LEAVE)
                    .eventAt(sessionEndedAt)
                    .source(LiveClassParticipantEventSource.RECONCILED)
                    .build());
        }

        if (!reconciledEvents.isEmpty()) {
            liveClassParticipantEventRepository.saveAll(reconciledEvents);
            log.info("Reconciled open attendances sessionId={} reconciledCount={}", sessionId, reconciledEvents.size());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceExportFile exportAttendanceExcel(AuthenticatedUser currentUser, Long sessionId) {
        authorizationService.requireInstituteAdmin(currentUser);
        LiveClassSession session = authorizationService.getInstituteSession(currentUser.instituteId(), sessionId);
        List<LiveClassAttendance> attendanceRows = liveClassAttendanceRepository.findAllForExport(sessionId);

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Attendance");
            createHeader(sheet);

            int rowIndex = 1;
            for (LiveClassAttendance attendance : attendanceRows) {
                Row row = sheet.createRow(rowIndex++);
                row.createCell(0).setCellValue(attendance.getStudent().getFirstName() + " " + attendance.getStudent().getLastName());
                row.createCell(1).setCellValue(attendance.getStudent().getEmail());
                row.createCell(2).setCellValue(session.getTitle());
                row.createCell(3).setCellValue(session.getCourse().getTitle());
                row.createCell(4).setCellValue(session.getBatch().getName());
                row.createCell(5).setCellValue(formatInstant(attendance.getFirstJoinAt()));
                row.createCell(6).setCellValue(formatInstant(attendance.getLastLeaveAt()));
                row.createCell(7).setCellValue(attendance.getTotalMinutes());
                row.createCell(8).setCellValue(attendance.isPresentFlag() ? "Yes" : "No");
            }

            for (int columnIndex = 0; columnIndex < 9; columnIndex++) {
                sheet.autoSizeColumn(columnIndex);
            }

            workbook.write(outputStream);
            String fileName = "attendance_%s_%s_%s.xlsx".formatted(
                    sanitizeFileToken(session.getCourse().getTitle()),
                    sanitizeFileToken(session.getBatch().getName()),
                    session.getScheduledStartAt().atZone(ZoneId.systemDefault()).toLocalDate());
            return new AttendanceExportFile(fileName, outputStream.toByteArray());
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to export attendance workbook", exception);
        }
    }

    private void recordJoinForUser(
            LiveClassSession session,
            User user,
            RoleType role,
            Instant eventAt,
            LiveClassParticipantEventSource source) {
        LiveClassParticipantEvent lastEvent = liveClassParticipantEventRepository
                .findTopBySession_IdAndUser_IdOrderByEventAtDesc(session.getId(), user.getId())
                .orElse(null);

        saveParticipantEvent(session, user, role, LiveClassParticipantEventType.JOIN, eventAt, source);

        if (role != RoleType.STUDENT) {
            return;
        }

        LiveClassAttendance attendance = liveClassAttendanceRepository.findBySession_IdAndStudent_Id(session.getId(), user.getId())
                .orElseGet(() -> LiveClassAttendance.builder()
                        .session(session)
                        .student(user)
                        .totalMinutes(0)
                        .joinCount(0)
                        .presentFlag(false)
                        .build());

        if (attendance.getFirstJoinAt() == null) {
            attendance.setFirstJoinAt(eventAt);
        }
        if (lastEvent == null || lastEvent.getEventType() != LiveClassParticipantEventType.JOIN) {
            attendance.setJoinCount(attendance.getJoinCount() + 1);
        }
        attendance.setPresentFlag(true);
        liveClassAttendanceRepository.save(attendance);

        log.info("Recorded live class join sessionId={} userId={} role={} eventAt={}",
                session.getId(), user.getId(), role, eventAt);
    }

    private void recordLeaveForUser(
            LiveClassSession session,
            User user,
            RoleType role,
            Instant eventAt,
            LiveClassParticipantEventSource source) {
        Instant openJoinAt = role == RoleType.STUDENT ? resolveOpenJoinStart(session.getId(), user.getId()) : null;
        saveParticipantEvent(session, user, role, LiveClassParticipantEventType.LEAVE, eventAt, source);

        if (role != RoleType.STUDENT) {
            return;
        }

        LiveClassAttendance attendance = liveClassAttendanceRepository.findBySession_IdAndStudent_Id(session.getId(), user.getId())
                .orElse(null);
        if (attendance == null) {
            return;
        }

        if (openJoinAt != null && !eventAt.isBefore(openJoinAt)) {
            attendance.setTotalMinutes(attendance.getTotalMinutes() + Duration.between(openJoinAt, eventAt).toMinutes());
        }
        attendance.setLastLeaveAt(eventAt);
        attendance.setPresentFlag(attendance.isPresentFlag() || attendance.getJoinCount() > 0);
        liveClassAttendanceRepository.save(attendance);

        log.info("Recorded live class leave sessionId={} userId={} role={} eventAt={}",
                session.getId(), user.getId(), role, eventAt);
    }

    private void saveParticipantEvent(
            LiveClassSession session,
            User user,
            RoleType role,
            LiveClassParticipantEventType eventType,
            Instant eventAt,
            LiveClassParticipantEventSource source) {
        liveClassParticipantEventRepository.save(LiveClassParticipantEvent.builder()
                .session(session)
                .user(user)
                .role(role)
                .eventType(eventType)
                .eventAt(eventAt)
                .source(source)
                .build());
    }

    private Instant resolveOpenJoinStart(Long sessionId, Long userId) {
        Instant openJoinAt = null;
        for (LiveClassParticipantEvent event : liveClassParticipantEventRepository.findAllBySession_IdAndUser_IdOrderByEventAtAsc(sessionId, userId)) {
            if (event.getEventType() == LiveClassParticipantEventType.JOIN) {
                if (openJoinAt == null) {
                    openJoinAt = event.getEventAt();
                }
            } else {
                openJoinAt = null;
            }
        }
        return openJoinAt;
    }

    private void ensureJoinable(LiveClassSession session) {
        if (session.getStatus() != LiveClassStatus.SCHEDULED && session.getStatus() != LiveClassStatus.LIVE) {
            throw new BusinessRuleException("Live class is not joinable in its current state");
        }
    }

    private Instant resolveEventTime(Instant requestedEventTime) {
        return requestedEventTime != null ? requestedEventTime : Instant.now();
    }

    private void createHeader(Sheet sheet) {
        Row header = sheet.createRow(0);
        header.createCell(0).setCellValue("Student Name");
        header.createCell(1).setCellValue("Student Email");
        header.createCell(2).setCellValue("Session Title");
        header.createCell(3).setCellValue("Course");
        header.createCell(4).setCellValue("Batch");
        header.createCell(5).setCellValue("First Join");
        header.createCell(6).setCellValue("Last Leave");
        header.createCell(7).setCellValue("Total Minutes");
        header.createCell(8).setCellValue("Present");
    }

    private String formatInstant(Instant value) {
        return value == null ? "" : EXCEL_DATE_TIME.format(value);
    }

    private String sanitizeFileToken(String value) {
        return value.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
    }
}
