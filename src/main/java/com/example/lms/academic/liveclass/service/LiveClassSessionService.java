package com.example.lms.academic.liveclass.service;

import com.example.lms.academic.liveclass.dto.CreateLiveClassRequest;
import com.example.lms.academic.liveclass.dto.EndLiveClassRequest;
import com.example.lms.academic.liveclass.dto.JitsiJoinPayloadResponse;
import com.example.lms.academic.liveclass.dto.LiveClassDetailResponse;
import com.example.lms.academic.liveclass.dto.LiveClassSummaryResponse;
import com.example.lms.academic.liveclass.dto.RecordingEventRequest;
import com.example.lms.academic.liveclass.enums.LiveClassStatus;
import com.example.lms.security.service.AuthenticatedUser;
import java.util.List;

public interface LiveClassSessionService {

    LiveClassDetailResponse createLiveClass(AuthenticatedUser currentUser, CreateLiveClassRequest request);

    List<LiveClassSummaryResponse> listInstituteLiveClasses(
            AuthenticatedUser currentUser,
            Long batchId,
            Long courseId,
            LiveClassStatus status);

    LiveClassDetailResponse getInstituteLiveClass(AuthenticatedUser currentUser, Long sessionId);

    List<LiveClassSummaryResponse> listTeacherLiveClasses(
            AuthenticatedUser currentUser,
            Long batchId,
            Long courseId,
            LiveClassStatus status);

    LiveClassDetailResponse getTeacherLiveClass(AuthenticatedUser currentUser, Long sessionId);

    List<LiveClassSummaryResponse> listStudentLiveClasses(
            AuthenticatedUser currentUser,
            Long batchId,
            Long courseId,
            LiveClassStatus status);

    LiveClassDetailResponse getStudentLiveClass(AuthenticatedUser currentUser, Long sessionId);

    LiveClassDetailResponse startSession(AuthenticatedUser currentUser, Long sessionId);

    LiveClassDetailResponse endSession(AuthenticatedUser currentUser, Long sessionId, EndLiveClassRequest request);

    LiveClassDetailResponse recordTeacherRecordingEvent(
            AuthenticatedUser currentUser,
            Long sessionId,
            RecordingEventRequest request);

    LiveClassDetailResponse cancelSession(AuthenticatedUser currentUser, Long sessionId);

    JitsiJoinPayloadResponse getTeacherMeetingPayload(AuthenticatedUser currentUser, Long sessionId);

    JitsiJoinPayloadResponse getStudentMeetingPayload(AuthenticatedUser currentUser, Long sessionId);
}
