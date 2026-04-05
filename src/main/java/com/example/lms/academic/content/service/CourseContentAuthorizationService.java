package com.example.lms.academic.content.service;

import com.example.lms.academic.batch.repository.BatchStudentRepository;
import com.example.lms.academic.batch.repository.BatchTeacherRepository;
import com.example.lms.academic.content.entity.CourseContent;
import com.example.lms.academic.content.enums.CourseContentStatus;
import com.example.lms.academic.content.enums.CourseContentType;
import com.example.lms.academic.content.repository.CourseContentRepository;
import com.example.lms.common.enums.RoleType;
import com.example.lms.common.exception.ForbiddenOperationException;
import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.security.service.AuthenticatedUser;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class CourseContentAuthorizationService {

    private final BatchTeacherRepository batchTeacherRepository;
    private final BatchStudentRepository batchStudentRepository;
    private final CourseContentRepository courseContentRepository;

    public void validateTeacherRole(AuthenticatedUser currentUser) {
        requireRole(currentUser, RoleType.TEACHER, "Only teachers can manage course content");
    }

    public void validateStudentRole(AuthenticatedUser currentUser) {
        requireRole(currentUser, RoleType.STUDENT, "Only students can access course content");
    }

    public void validateTeacherAssignedToBatch(Long batchId, Long teacherUserId, Long instituteId) {
        boolean assignedToBatch = batchTeacherRepository
                .existsByBatch_IdAndBatch_Institute_IdAndTeacher_Id(batchId, instituteId, teacherUserId);
        if (!assignedToBatch) {
            log.warn("Rejecting teacher batch access batchId={} teacherId={} instituteId={} reason=not-assigned",
                    batchId, teacherUserId, instituteId);
            throw new ForbiddenOperationException("Teacher is not assigned to the requested batch");
        }
    }

    public void validateStudentAssignedToBatch(Long batchId, Long studentUserId, Long instituteId) {
        boolean assignedToBatch = batchStudentRepository
                .existsByBatch_IdAndBatch_Institute_IdAndStudent_Id(batchId, instituteId, studentUserId);
        if (!assignedToBatch) {
            log.warn("Rejecting student batch access batchId={} studentId={} instituteId={} reason=not-assigned",
                    batchId, studentUserId, instituteId);
            throw new ForbiddenOperationException("Student is not assigned to the requested batch");
        }
    }

    public CourseContent validateTeacherCanManageContent(Long contentId, Long teacherUserId, Long instituteId) {
        return courseContentRepository.findTeacherManagedContentById(contentId, instituteId, teacherUserId)
                .orElseGet(() -> diagnoseTeacherManagementFailure(contentId, teacherUserId, instituteId));
    }

    public CourseContent validateTeacherCanViewContent(Long contentId, Long teacherUserId, Long instituteId) {
        return courseContentRepository.findTeacherVisibleContentById(
                        contentId,
                        instituteId,
                        teacherUserId,
                        CourseContentType.OTHER)
                .orElseGet(() -> diagnoseTeacherVisibilityFailure(contentId, teacherUserId, instituteId));
    }

    public CourseContent validateStudentCanViewContent(Long contentId, Long studentUserId, Long instituteId) {
        return courseContentRepository.findStudentVisibleContentById(
                        contentId,
                        instituteId,
                        studentUserId,
                        CourseContentStatus.PUBLISHED,
                        CourseContentType.OTHER)
                .orElseGet(() -> diagnoseStudentVisibilityFailure(contentId, studentUserId, instituteId));
    }

    public void validateInstituteOwnership(AuthenticatedUser currentUser, Long instituteId) {
        if (currentUser == null || currentUser.instituteId() == null) {
            throw new ForbiddenOperationException("Authenticated user does not belong to an institute");
        }
        if (!Objects.equals(currentUser.instituteId(), instituteId)) {
            log.warn("Rejecting institute access userId={} userInstituteId={} targetInstituteId={}",
                    currentUser.id(), currentUser.instituteId(), instituteId);
            throw new ForbiddenOperationException("You do not have access to this institute's content");
        }
    }

    public void validateContentVisibilityForStudent(CourseContent content) {
        if (content.isDeleted()) {
            throw new ResourceNotFoundException("Content not found");
        }
        if (!isStudentVisible(content)) {
            log.warn("Rejecting student content access contentId={} batchId={} status={} uploadCompleted={} reason=not-visible",
                    content.getId(), content.getBatch().getId(), content.getStatus(), content.isUploadCompleted());
            throw new ForbiddenOperationException("Content is not available for students");
        }
    }

    public void validateUploadOwnership(AuthenticatedUser currentUser, CourseContent content) {
        requireRole(currentUser, RoleType.TEACHER, "Only teachers can complete uploads");
        if (!Objects.equals(content.getUploadedByUser().getId(), currentUser.id())) {
            throw new ForbiddenOperationException("Only the teacher who initialized the upload can complete it");
        }
    }

    private void requireRole(AuthenticatedUser currentUser, RoleType role, String message) {
        if (currentUser == null || currentUser.role() != role) {
            throw new ForbiddenOperationException(message);
        }
    }

    private CourseContent diagnoseTeacherManagementFailure(Long contentId, Long teacherUserId, Long instituteId) {
        CourseContent content = courseContentRepository.findByIdAndDeletedFalse(contentId)
                .orElseThrow(() -> new ResourceNotFoundException("Content not found"));
        if (!Objects.equals(content.getInstitute().getId(), instituteId)) {
            log.warn("Rejecting teacher content management contentId={} teacherId={} teacherInstituteId={} contentInstituteId={} reason=institute-mismatch",
                    contentId, teacherUserId, instituteId, content.getInstitute().getId());
            throw new ForbiddenOperationException("You do not have access to this institute's content");
        }
        validateTeacherAssignedToBatch(content.getBatch().getId(), teacherUserId, instituteId);
        return content;
    }

    private CourseContent diagnoseTeacherVisibilityFailure(Long contentId, Long teacherUserId, Long instituteId) {
        CourseContent content = validateTeacherCanManageContent(contentId, teacherUserId, instituteId);
        if (!isTeacherVisible(content)) {
            log.warn("Hiding teacher content from listing/detail contentId={} teacherId={} batchId={} status={} uploadCompleted={}",
                    contentId, teacherUserId, content.getBatch().getId(), content.getStatus(), content.isUploadCompleted());
            throw new ResourceNotFoundException("Content not found");
        }
        return content;
    }

    private CourseContent diagnoseStudentVisibilityFailure(Long contentId, Long studentUserId, Long instituteId) {
        CourseContent content = courseContentRepository.findByIdAndDeletedFalse(contentId)
                .orElseThrow(() -> new ResourceNotFoundException("Content not found"));
        if (!Objects.equals(content.getInstitute().getId(), instituteId)) {
            log.warn("Rejecting student content access contentId={} studentId={} studentInstituteId={} contentInstituteId={} reason=institute-mismatch",
                    contentId, studentUserId, instituteId, content.getInstitute().getId());
            throw new ForbiddenOperationException("You do not have access to this institute's content");
        }
        validateStudentAssignedToBatch(content.getBatch().getId(), studentUserId, instituteId);
        validateContentVisibilityForStudent(content);
        return content;
    }

    private boolean isTeacherVisible(CourseContent content) {
        return !content.isDeleted() && (content.isUploadCompleted() || content.getContentType() == CourseContentType.OTHER);
    }

    private boolean isStudentVisible(CourseContent content) {
        return !content.isDeleted()
                && content.getStatus() == CourseContentStatus.PUBLISHED
                && (content.isUploadCompleted() || content.getContentType() == CourseContentType.OTHER);
    }
}
