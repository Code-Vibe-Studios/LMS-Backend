package com.example.lms.academic.content.service;

import com.example.lms.academic.content.dto.CourseContentListResponse;
import com.example.lms.academic.content.dto.CourseContentResponse;
import com.example.lms.academic.content.dto.StudentContentAccessUrlResponse;
import com.example.lms.academic.content.dto.UpdateProgressRequest;
import com.example.lms.security.service.AuthenticatedUser;

public interface StudentCourseContentService {

    CourseContentListResponse getContents(
            AuthenticatedUser currentUser,
            Long batchId,
            Long courseId,
            String title,
            int page,
            int size);

    CourseContentResponse getContent(AuthenticatedUser currentUser, Long contentId);

    StudentContentAccessUrlResponse generateAccessUrl(AuthenticatedUser currentUser, Long contentId);

    CourseContentResponse updateProgress(AuthenticatedUser currentUser, Long contentId, UpdateProgressRequest request);
}
