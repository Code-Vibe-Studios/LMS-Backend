package com.example.lms.academic.assessment.service;

import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentAttempt;
import com.example.lms.academic.assessment.repository.AssessmentAttemptRepository;
import com.example.lms.academic.assessment.repository.AssessmentRepository;
import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.batch.repository.BatchRepository;
import com.example.lms.academic.batch.repository.BatchStudentRepository;
import com.example.lms.academic.batch.repository.BatchTeacherRepository;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.academic.course.repository.CourseRepository;
import com.example.lms.common.enums.RoleType;
import com.example.lms.common.exception.ForbiddenOperationException;
import com.example.lms.common.exception.InvalidBatchMappingException;
import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.user.entity.User;
import com.example.lms.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AssessmentAuthorizationServiceImpl implements AssessmentAuthorizationService {

    private final AssessmentRepository assessmentRepository;
    private final AssessmentAttemptRepository assessmentAttemptRepository;
    private final BatchRepository batchRepository;
    private final CourseRepository courseRepository;
    private final BatchTeacherRepository batchTeacherRepository;
    private final BatchStudentRepository batchStudentRepository;
    private final UserRepository userRepository;

    public AssessmentAuthorizationServiceImpl(
            AssessmentRepository assessmentRepository,
            AssessmentAttemptRepository assessmentAttemptRepository,
            BatchRepository batchRepository,
            CourseRepository courseRepository,
            BatchTeacherRepository batchTeacherRepository,
            BatchStudentRepository batchStudentRepository,
            UserRepository userRepository) {
        this.assessmentRepository = assessmentRepository;
        this.assessmentAttemptRepository = assessmentAttemptRepository;
        this.batchRepository = batchRepository;
        this.courseRepository = courseRepository;
        this.batchTeacherRepository = batchTeacherRepository;
        this.batchStudentRepository = batchStudentRepository;
        this.userRepository = userRepository;
    }

    @Override
    public void requireTeacher(AuthenticatedUser currentUser) {
        if (currentUser.role() != RoleType.TEACHER) {
            throw new ForbiddenOperationException("Only teachers can perform this action");
        }
    }

    @Override
    public void requireStudent(AuthenticatedUser currentUser) {
        if (currentUser.role() != RoleType.STUDENT) {
            throw new ForbiddenOperationException("Only students can perform this action");
        }
    }

    @Override
    public void requireInstituteAdmin(AuthenticatedUser currentUser) {
        if (currentUser.role() != RoleType.INSTITUTE_ADMIN && currentUser.role() != RoleType.MANAGER) {
            throw new ForbiddenOperationException("Only institute admins or managers can perform this action");
        }
    }

    @Override
    public Course getCourse(Long instituteId, Long courseId) {
        return courseRepository.findByIdAndInstitute_Id(courseId, instituteId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
    }

    @Override
    public Batch getBatch(Long instituteId, Long batchId) {
        return batchRepository.findByIdAndInstitute_Id(batchId, instituteId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found"));
    }

    @Override
    public User getTeacher(Long instituteId, Long teacherId) {
        return userRepository.findByIdAndInstitute_IdAndRole(teacherId, instituteId, RoleType.TEACHER)
                .orElseThrow(() -> new ResourceNotFoundException("Teacher not found"));
    }

    @Override
    public User getStudent(Long instituteId, Long studentId) {
        return userRepository.findByIdAndInstitute_IdAndRole(studentId, instituteId, RoleType.STUDENT)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
    }

    @Override
    public Assessment getTeacherManagedAssessment(Long instituteId, Long teacherId, Long assessmentId) {
        return assessmentRepository.findTeacherManagedAssessmentById(assessmentId, instituteId, teacherId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment not found"));
    }

    @Override
    public Assessment getStudentVisibleAssessment(Long instituteId, Long studentId, Long assessmentId) {
        return assessmentRepository.findStudentVisibleAssessmentById(
                        assessmentId,
                        instituteId,
                        studentId,
                        com.example.lms.academic.assessment.enums.AssessmentStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment not found"));
    }

    @Override
    public Assessment getInstituteAssessment(Long instituteId, Long assessmentId) {
        return assessmentRepository.findByIdAndInstitute_Id(assessmentId, instituteId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment not found"));
    }

    @Override
    public AssessmentAttempt getTeacherSubmission(Long instituteId, Long teacherId, Long assessmentId, Long attemptId) {
        Assessment assessment = getTeacherManagedAssessment(instituteId, teacherId, assessmentId);
        AssessmentAttempt attempt = assessmentAttemptRepository.findByIdAndAssessment_Id(attemptId, assessmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment submission not found"));
        validateTeacherAssignedToBatch(assessment.getBatch().getId(), teacherId, instituteId);
        return attempt;
    }

    @Override
    public AssessmentAttempt getStudentAttempt(Long instituteId, Long studentId, Long assessmentId, Long attemptId) {
        AssessmentAttempt attempt = assessmentAttemptRepository.findByIdAndAssessment_IdAndStudent_Id(attemptId, assessmentId, studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment attempt not found"));
        if (!attempt.getAssessment().getInstitute().getId().equals(instituteId)) {
            throw new ForbiddenOperationException("Assessment attempt does not belong to your institute");
        }
        validateStudentAssignedToBatch(attempt.getBatch().getId(), studentId, instituteId);
        return attempt;
    }

    @Override
    public void validateBatchCourseMapping(Batch batch, Course course) {
        if (!batch.getCourse().getId().equals(course.getId())) {
            throw new InvalidBatchMappingException("Batch does not belong to the specified course");
        }
    }

    @Override
    public void validateTeacherAssignedToBatch(Long batchId, Long teacherId, Long instituteId) {
        if (!batchTeacherRepository.existsByBatch_IdAndBatch_Institute_IdAndTeacher_Id(batchId, instituteId, teacherId)) {
            throw new ForbiddenOperationException("Teacher is not assigned to this batch");
        }
    }

    @Override
    public void validateStudentAssignedToBatch(Long batchId, Long studentId, Long instituteId) {
        if (!batchStudentRepository.existsByBatch_IdAndBatch_Institute_IdAndStudent_Id(batchId, instituteId, studentId)) {
            throw new ForbiddenOperationException("Student is not assigned to this batch");
        }
    }
}
