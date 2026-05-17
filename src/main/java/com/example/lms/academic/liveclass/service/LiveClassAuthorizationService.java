package com.example.lms.academic.liveclass.service;

import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.batch.repository.BatchRepository;
import com.example.lms.academic.batch.repository.BatchStudentRepository;
import com.example.lms.academic.batch.repository.BatchTeacherRepository;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.academic.course.repository.CourseRepository;
import com.example.lms.academic.liveclass.entity.LiveClassSession;
import com.example.lms.academic.liveclass.repository.LiveClassSessionRepository;
import com.example.lms.common.enums.RoleType;
import com.example.lms.common.exception.ForbiddenOperationException;
import com.example.lms.common.exception.InvalidBatchMappingException;
import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.user.entity.User;
import com.example.lms.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LiveClassAuthorizationService {

    private final LiveClassSessionRepository liveClassSessionRepository;
    private final BatchRepository batchRepository;
    private final CourseRepository courseRepository;
    private final BatchTeacherRepository batchTeacherRepository;
    private final BatchStudentRepository batchStudentRepository;
    private final UserRepository userRepository;

    public void requireInstituteAdmin(AuthenticatedUser currentUser) {
        if (currentUser.role() != RoleType.INSTITUTE_ADMIN && currentUser.role() != RoleType.MANAGER) {
            throw new ForbiddenOperationException("Only institute admins or managers can perform this action");
        }
    }

    public void requireTeacher(AuthenticatedUser currentUser) {
        if (currentUser.role() != RoleType.TEACHER) {
            throw new ForbiddenOperationException("Only teachers can perform this action");
        }
    }

    public void requireStudent(AuthenticatedUser currentUser) {
        if (currentUser.role() != RoleType.STUDENT) {
            throw new ForbiddenOperationException("Only students can perform this action");
        }
    }

    public Batch getBatch(Long instituteId, Long batchId) {
        return batchRepository.findByIdAndInstitute_Id(batchId, instituteId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found"));
    }

    public Course getCourse(Long instituteId, Long courseId) {
        return courseRepository.findByIdAndInstitute_Id(courseId, instituteId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
    }

    public User getInstituteAdmin(Long instituteId, Long userId) {
        return getUserByRole(instituteId, userId, RoleType.INSTITUTE_ADMIN, "Institute admin not found");
    }

    public User getInstituteOperator(Long instituteId, Long userId, RoleType role) {
        if (role == RoleType.INSTITUTE_ADMIN) {
            return getInstituteAdmin(instituteId, userId);
        }
        if (role == RoleType.MANAGER) {
            return getUserByRole(instituteId, userId, RoleType.MANAGER, "Manager not found");
        }
        throw new ForbiddenOperationException("Only institute admins or managers can perform this action");
    }

    public User getTeacher(Long instituteId, Long userId) {
        return getUserByRole(instituteId, userId, RoleType.TEACHER, "Teacher not found");
    }

    public User getStudent(Long instituteId, Long userId) {
        return getUserByRole(instituteId, userId, RoleType.STUDENT, "Student not found");
    }

    public User getTeacherOrAdmin(Long instituteId, Long userId, RoleType role) {
        if (role == RoleType.TEACHER) {
            return getTeacher(instituteId, userId);
        }
        if (role == RoleType.INSTITUTE_ADMIN) {
            return getInstituteAdmin(instituteId, userId);
        }
        throw new ForbiddenOperationException("Unsupported live class role");
    }

    public void validateBatchCourseMapping(Batch batch, Course course) {
        if (!batch.getCourse().getId().equals(course.getId())) {
            throw new InvalidBatchMappingException("Batch does not belong to the specified course");
        }
    }

    public void validateTeacherAssignedToBatch(Long batchId, Long teacherId, Long instituteId) {
        if (!batchTeacherRepository.existsByBatch_IdAndBatch_Institute_IdAndTeacher_Id(batchId, instituteId, teacherId)) {
            throw new ForbiddenOperationException("Teacher is not assigned to this batch");
        }
    }

    public void validateStudentAssignedToBatch(Long batchId, Long studentId, Long instituteId) {
        if (!batchStudentRepository.existsByBatch_IdAndBatch_Institute_IdAndStudent_Id(batchId, instituteId, studentId)) {
            throw new ForbiddenOperationException("Student is not assigned to this batch");
        }
    }

    public LiveClassSession getInstituteSession(Long instituteId, Long sessionId) {
        return liveClassSessionRepository.findByIdAndInstitute_Id(sessionId, instituteId)
                .orElseThrow(() -> new ResourceNotFoundException("Live class session not found"));
    }

    public LiveClassSession getTeacherSession(AuthenticatedUser currentUser, Long sessionId) {
        LiveClassSession session = getInstituteSession(currentUser.instituteId(), sessionId);
        validateTeacherAssignedToBatch(session.getBatch().getId(), currentUser.id(), currentUser.instituteId());
        return session;
    }

    public LiveClassSession getStudentSession(AuthenticatedUser currentUser, Long sessionId) {
        LiveClassSession session = getInstituteSession(currentUser.instituteId(), sessionId);
        validateStudentAssignedToBatch(session.getBatch().getId(), currentUser.id(), currentUser.instituteId());
        return session;
    }

    private User getUserByRole(Long instituteId, Long userId, RoleType role, String notFoundMessage) {
        return userRepository.findByIdAndInstitute_IdAndRole(userId, instituteId, role)
                .orElseThrow(() -> new ResourceNotFoundException(notFoundMessage));
    }
}
