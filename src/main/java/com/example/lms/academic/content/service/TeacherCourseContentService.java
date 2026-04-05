package com.example.lms.academic.content.service;

import com.example.lms.academic.content.dto.CompleteUploadRequest;
import com.example.lms.academic.content.dto.CourseContentListResponse;
import com.example.lms.academic.content.dto.CourseContentResponse;
import com.example.lms.academic.content.dto.ReorderCourseContentRequest;
import com.example.lms.academic.content.dto.UpdateCourseContentRequest;
import com.example.lms.academic.content.dto.UploadInitRequest;
import com.example.lms.academic.content.dto.UploadInitResponse;
import com.example.lms.academic.content.enums.CourseContentStatus;
import com.example.lms.academic.content.enums.CourseContentType;
import com.example.lms.security.service.AuthenticatedUser;
import java.util.List;

public interface TeacherCourseContentService {

    UploadInitResponse initializeUpload(AuthenticatedUser currentUser, UploadInitRequest request);

    CourseContentResponse completeUpload(AuthenticatedUser currentUser, Long contentId, CompleteUploadRequest request);

    CourseContentListResponse getContents(
            AuthenticatedUser currentUser,
            Long batchId,
            Long courseId,
            CourseContentStatus status,
            CourseContentType contentType,
            Long uploadedBy,
            String title,
            int page,
            int size);

    CourseContentResponse getContent(AuthenticatedUser currentUser, Long contentId);

    CourseContentResponse updateContent(AuthenticatedUser currentUser, Long contentId, UpdateCourseContentRequest request);

    Long deleteContent(AuthenticatedUser currentUser, Long contentId);

    CourseContentResponse updateStatus(AuthenticatedUser currentUser, Long contentId, CourseContentStatus status);

    List<CourseContentResponse> reorderContent(AuthenticatedUser currentUser, ReorderCourseContentRequest request);
}
