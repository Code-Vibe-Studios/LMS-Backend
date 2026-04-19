package com.example.lms.academic.assessment.service;

import com.example.lms.academic.assessment.entity.Assessment;
import com.example.lms.academic.assessment.entity.AssessmentAttempt;
import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.user.entity.User;

public interface AssessmentAuthorizationService {

    void requireTeacher(AuthenticatedUser currentUser);

    void requireStudent(AuthenticatedUser currentUser);

    void requireInstituteAdmin(AuthenticatedUser currentUser);

    Course getCourse(Long instituteId, Long courseId);

    Batch getBatch(Long instituteId, Long batchId);

    User getTeacher(Long instituteId, Long teacherId);

    User getStudent(Long instituteId, Long studentId);

    Assessment getTeacherManagedAssessment(Long instituteId, Long teacherId, Long assessmentId);

    Assessment getStudentVisibleAssessment(Long instituteId, Long studentId, Long assessmentId);

    Assessment getInstituteAssessment(Long instituteId, Long assessmentId);

    AssessmentAttempt getTeacherSubmission(Long instituteId, Long teacherId, Long assessmentId, Long attemptId);

    AssessmentAttempt getStudentAttempt(Long instituteId, Long studentId, Long assessmentId, Long attemptId);

    void validateBatchCourseMapping(Batch batch, Course course);

    void validateTeacherAssignedToBatch(Long batchId, Long teacherId, Long instituteId);

    void validateStudentAssignedToBatch(Long batchId, Long studentId, Long instituteId);
}
