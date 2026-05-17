package com.example.lms.academic.batch.service;

import com.example.lms.academic.batch.dto.BatchMembershipMutationResponse;
import com.example.lms.academic.batch.dto.BatchStudentAssignmentRequest;
import com.example.lms.academic.batch.dto.BatchStudentResponse;
import com.example.lms.academic.batch.dto.BatchTeacherAssignmentRequest;
import com.example.lms.academic.batch.dto.BatchTeacherResponse;
import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.batch.entity.BatchStudent;
import com.example.lms.academic.batch.entity.BatchTeacher;
import com.example.lms.academic.batch.mapper.BatchMembershipMapper;
import com.example.lms.academic.batch.repository.BatchRepository;
import com.example.lms.academic.batch.repository.BatchStudentRepository;
import com.example.lms.academic.batch.repository.BatchTeacherRepository;
import com.example.lms.common.enums.RoleType;
import com.example.lms.common.enums.Status;
import com.example.lms.common.exception.BusinessRuleException;
import com.example.lms.common.exception.ForbiddenOperationException;
import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.common.exception.ValidationException;
import com.example.lms.notification.email.EmailNotificationService;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.user.entity.User;
import com.example.lms.user.repository.UserRepository;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BatchMembershipService {

    private final BatchRepository batchRepository;
    private final BatchTeacherRepository batchTeacherRepository;
    private final BatchStudentRepository batchStudentRepository;
    private final UserRepository userRepository;
    private final BatchMembershipMapper batchMembershipMapper;
    private final EmailNotificationService emailNotificationService;

    public BatchMembershipService(
            BatchRepository batchRepository,
            BatchTeacherRepository batchTeacherRepository,
            BatchStudentRepository batchStudentRepository,
            UserRepository userRepository,
            BatchMembershipMapper batchMembershipMapper,
            EmailNotificationService emailNotificationService) {
        this.batchRepository = batchRepository;
        this.batchTeacherRepository = batchTeacherRepository;
        this.batchStudentRepository = batchStudentRepository;
        this.userRepository = userRepository;
        this.batchMembershipMapper = batchMembershipMapper;
        this.emailNotificationService = emailNotificationService;
    }

    @Transactional(readOnly = true)
    public List<BatchTeacherResponse> getBatchTeachers(Long batchId, AuthenticatedUser currentUser) {
        Long instituteId = requireInstituteAdmin(currentUser);
        validateBatchAccess(batchId, instituteId);
        return batchTeacherRepository.findAllByBatchId(batchId).stream()
                .map(batchMembershipMapper::toTeacherResponse)
                .toList();
    }

    public BatchMembershipMutationResponse addTeachers(
            Long batchId,
            BatchTeacherAssignmentRequest request,
            AuthenticatedUser currentUser) {
        Long instituteId = requireInstituteAdmin(currentUser);
        Batch batch = validateBatchAccess(batchId, instituteId);
        Set<Long> teacherIds = normalizeIds(request.teacherIds());
        requireIdsPresent(teacherIds, "Teacher ids are required");

        Map<Long, User> teachersById = validateTeachersForInstitute(teacherIds, instituteId, true);
        Set<Long> existingTeacherIds = new LinkedHashSet<>(
                batchTeacherRepository.findAssignedTeacherIds(batchId, teacherIds)
        );

        List<Long> addedIds = teacherIds.stream()
                .filter(teacherId -> !existingTeacherIds.contains(teacherId))
                .toList();
        List<Long> skippedIds = teacherIds.stream()
                .filter(existingTeacherIds::contains)
                .toList();

        if (!addedIds.isEmpty()) {
            batchTeacherRepository.saveAll(addedIds.stream()
                    .map(teacherId -> createBatchTeacher(batch, teachersById.get(teacherId)))
                    .toList());
            notifyTeachersAssigned(batch, addedIds, teachersById);
        }

        return batchMembershipMapper.toMutationResponse(
                batchId,
                addedIds,
                skippedIds,
                List.of(),
                "Teachers assigned successfully"
        );
    }

    public BatchMembershipMutationResponse replaceTeachers(
            Long batchId,
            BatchTeacherAssignmentRequest request,
            AuthenticatedUser currentUser) {
        Long instituteId = requireInstituteAdmin(currentUser);
        Batch batch = validateBatchAccess(batchId, instituteId);
        Set<Long> teacherIds = normalizeIds(request.teacherIds());
        Map<Long, User> teachersById = validateTeachersForInstitute(teacherIds, instituteId, true);

        List<BatchTeacher> existingAssignments = batchTeacherRepository.findAllByBatchId(batchId);
        Set<Long> existingTeacherIds = existingAssignments.stream()
                .map(assignment -> assignment.getTeacher().getId())
                .collect(Collectors.toCollection(LinkedHashSet::new));

        List<Long> addedIds = teacherIds.stream()
                .filter(teacherId -> !existingTeacherIds.contains(teacherId))
                .toList();
        List<Long> removedIds = existingTeacherIds.stream()
                .filter(existingTeacherId -> !teacherIds.contains(existingTeacherId))
                .toList();
        Map<Long, User> existingTeachersById = existingAssignments.stream()
                .collect(Collectors.toMap(assignment -> assignment.getTeacher().getId(), BatchTeacher::getTeacher));

        if (!removedIds.isEmpty()) {
            batchTeacherRepository.deleteAll(existingAssignments.stream()
                    .filter(assignment -> removedIds.contains(assignment.getTeacher().getId()))
                    .toList());
        }

        if (!addedIds.isEmpty()) {
            batchTeacherRepository.saveAll(addedIds.stream()
                    .map(teacherId -> createBatchTeacher(batch, teachersById.get(teacherId)))
                    .toList());
        }
        notifyTeachersRemoved(batch, removedIds, existingTeachersById);
        notifyTeachersAssigned(batch, addedIds, teachersById);

        return batchMembershipMapper.toMutationResponse(
                batchId,
                addedIds,
                List.of(),
                removedIds,
                "Teacher membership replaced successfully"
        );
    }

    public BatchMembershipMutationResponse removeTeacher(
            Long batchId,
            Long teacherId,
            AuthenticatedUser currentUser) {
        Long instituteId = requireInstituteAdmin(currentUser);
        Batch batch = validateBatchAccess(batchId, instituteId);
        validateTeacherForInstitute(teacherId, instituteId, false);

        BatchTeacher batchTeacher = batchTeacherRepository.findByBatch_IdAndTeacher_Id(batchId, teacherId)
                .orElseThrow(() -> new ResourceNotFoundException("Teacher is not assigned to this batch"));
        batchTeacherRepository.delete(batchTeacher);
        emailNotificationService.notifyTeacherRemovedFromBatch(batchTeacher.getTeacher(), batch);

        return batchMembershipMapper.toMutationResponse(
                batchId,
                List.of(),
                List.of(),
                List.of(teacherId),
                "Teacher removed from batch successfully"
        );
    }

    @Transactional(readOnly = true)
    public List<BatchStudentResponse> getBatchStudents(Long batchId, AuthenticatedUser currentUser) {
        Long instituteId = requireInstituteAdmin(currentUser);
        validateBatchAccess(batchId, instituteId);
        return batchStudentRepository.findAllByBatchId(batchId).stream()
                .map(batchMembershipMapper::toStudentResponse)
                .toList();
    }

    public BatchMembershipMutationResponse addStudents(
            Long batchId,
            BatchStudentAssignmentRequest request,
            AuthenticatedUser currentUser) {
        Long instituteId = requireInstituteAdmin(currentUser);
        Batch batch = validateBatchAccess(batchId, instituteId);
        Set<Long> studentIds = normalizeIds(request.studentIds());
        requireIdsPresent(studentIds, "Student ids are required");

        Map<Long, User> studentsById = validateStudentsForInstitute(studentIds, instituteId, true);
        Set<Long> existingStudentIds = new LinkedHashSet<>(
                batchStudentRepository.findAssignedStudentIds(batchId, studentIds)
        );

        List<Long> addedIds = studentIds.stream()
                .filter(studentId -> !existingStudentIds.contains(studentId))
                .toList();
        List<Long> skippedIds = studentIds.stream()
                .filter(existingStudentIds::contains)
                .toList();

        if (!addedIds.isEmpty()) {
            batchStudentRepository.saveAll(addedIds.stream()
                    .map(studentId -> createBatchStudent(batch, studentsById.get(studentId)))
                    .toList());
            notifyStudentsAssigned(batch, addedIds, studentsById, instituteId);
        }

        return batchMembershipMapper.toMutationResponse(
                batchId,
                addedIds,
                skippedIds,
                List.of(),
                "Students assigned successfully"
        );
    }

    public BatchMembershipMutationResponse replaceStudents(
            Long batchId,
            BatchStudentAssignmentRequest request,
            AuthenticatedUser currentUser) {
        Long instituteId = requireInstituteAdmin(currentUser);
        Batch batch = validateBatchAccess(batchId, instituteId);
        Set<Long> studentIds = normalizeIds(request.studentIds());
        Map<Long, User> studentsById = validateStudentsForInstitute(studentIds, instituteId, true);

        List<BatchStudent> existingAssignments = batchStudentRepository.findAllByBatchId(batchId);
        Set<Long> existingStudentIds = existingAssignments.stream()
                .map(assignment -> assignment.getStudent().getId())
                .collect(Collectors.toCollection(LinkedHashSet::new));

        List<Long> addedIds = studentIds.stream()
                .filter(studentId -> !existingStudentIds.contains(studentId))
                .toList();
        List<Long> removedIds = existingStudentIds.stream()
                .filter(existingStudentId -> !studentIds.contains(existingStudentId))
                .toList();
        Map<Long, User> existingStudentsById = existingAssignments.stream()
                .collect(Collectors.toMap(assignment -> assignment.getStudent().getId(), BatchStudent::getStudent));

        if (!removedIds.isEmpty()) {
            batchStudentRepository.deleteAll(existingAssignments.stream()
                    .filter(assignment -> removedIds.contains(assignment.getStudent().getId()))
                    .toList());
        }

        if (!addedIds.isEmpty()) {
            batchStudentRepository.saveAll(addedIds.stream()
                    .map(studentId -> createBatchStudent(batch, studentsById.get(studentId)))
                    .toList());
        }
        notifyStudentsRemoved(batch, removedIds, existingStudentsById);
        notifyStudentsAssigned(batch, addedIds, studentsById, instituteId);

        return batchMembershipMapper.toMutationResponse(
                batchId,
                addedIds,
                List.of(),
                removedIds,
                "Student membership replaced successfully"
        );
    }

    public BatchMembershipMutationResponse removeStudent(
            Long batchId,
            Long studentId,
            AuthenticatedUser currentUser) {
        Long instituteId = requireInstituteAdmin(currentUser);
        Batch batch = validateBatchAccess(batchId, instituteId);
        validateStudentForInstitute(studentId, instituteId, false);

        BatchStudent batchStudent = batchStudentRepository.findByBatch_IdAndStudent_Id(batchId, studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student is not assigned to this batch"));
        batchStudentRepository.delete(batchStudent);
        emailNotificationService.notifyStudentRemovedFromBatch(batchStudent.getStudent(), batch);

        return batchMembershipMapper.toMutationResponse(
                batchId,
                List.of(),
                List.of(),
                List.of(studentId),
                "Student removed from batch successfully"
        );
    }

    private Long requireInstituteAdmin(AuthenticatedUser currentUser) {
        if (currentUser == null
                || (currentUser.role() != RoleType.INSTITUTE_ADMIN && currentUser.role() != RoleType.MANAGER)
                || currentUser.instituteId() == null) {
            throw new ForbiddenOperationException("Only institute admins or managers can manage batch membership");
        }
        return currentUser.instituteId();
    }

    private Batch validateBatchAccess(Long batchId, Long instituteId) {
        Batch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found"));

        if (batch.getInstitute() == null || !Objects.equals(batch.getInstitute().getId(), instituteId)) {
            throw new ForbiddenOperationException("Batch does not belong to your institute");
        }

        return batch;
    }

    private User validateTeacherForInstitute(Long teacherId, Long instituteId, boolean requireActive) {
        return validateUserForInstitute(teacherId, instituteId, RoleType.TEACHER, requireActive);
    }

    private User validateStudentForInstitute(Long studentId, Long instituteId, boolean requireActive) {
        return validateUserForInstitute(studentId, instituteId, RoleType.STUDENT, requireActive);
    }

    private Map<Long, User> validateTeachersForInstitute(
            Collection<Long> teacherIds,
            Long instituteId,
            boolean requireActive) {
        return validateUsersForInstitute(teacherIds, instituteId, RoleType.TEACHER, requireActive);
    }

    private Map<Long, User> validateStudentsForInstitute(
            Collection<Long> studentIds,
            Long instituteId,
            boolean requireActive) {
        return validateUsersForInstitute(studentIds, instituteId, RoleType.STUDENT, requireActive);
    }

    private User validateUserForInstitute(
            Long userId,
            Long instituteId,
            RoleType expectedRole,
            boolean requireActive) {
        User user = userRepository.findDetailedById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(roleLabel(expectedRole) + " not found"));

        validateUsersForInstitute(List.of(userId), instituteId, expectedRole, requireActive);
        return user;
    }

    private Map<Long, User> validateUsersForInstitute(
            Collection<Long> userIds,
            Long instituteId,
            RoleType expectedRole,
            boolean requireActive) {
        if (userIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, User> usersById = userRepository.findAllByIdIn(userIds).stream()
                .collect(Collectors.toMap(User::getId, user -> user));

        List<Long> missingIds = userIds.stream()
                .filter(userId -> !usersById.containsKey(userId))
                .toList();
        if (!missingIds.isEmpty()) {
            throw new ResourceNotFoundException(roleLabel(expectedRole) + " not found for ids: " + joinIds(missingIds));
        }

        List<Long> crossInstituteIds = userIds.stream()
                .filter(userId -> {
                    User user = usersById.get(userId);
                    return user.getInstitute() == null || !Objects.equals(user.getInstitute().getId(), instituteId);
                })
                .toList();
        if (!crossInstituteIds.isEmpty()) {
            throw new ForbiddenOperationException(
                    roleLabel(expectedRole) + " does not belong to your institute for ids: " + joinIds(crossInstituteIds));
        }

        List<Long> wrongRoleIds = userIds.stream()
                .filter(userId -> usersById.get(userId).getRole() != expectedRole)
                .toList();
        if (!wrongRoleIds.isEmpty()) {
            throw new BusinessRuleException(
                    roleLabel(expectedRole) + " role mismatch for ids: " + joinIds(wrongRoleIds));
        }

        if (requireActive) {
            List<Long> inactiveIds = userIds.stream()
                    .filter(userId -> usersById.get(userId).getStatus() != Status.ACTIVE)
                    .toList();
            if (!inactiveIds.isEmpty()) {
                throw new BusinessRuleException(
                        "Inactive " + roleLabel(expectedRole).toLowerCase(Locale.ROOT)
                                + " cannot be assigned for ids: " + joinIds(inactiveIds));
            }
        }

        return userIds.stream().collect(Collectors.toMap(
                userId -> userId,
                usersById::get,
                (existing, replacement) -> existing,
                LinkedHashMap::new
        ));
    }

    private Set<Long> normalizeIds(Collection<Long> ids) {
        return ids == null ? Set.of() : ids.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private void requireIdsPresent(Collection<Long> ids, String message) {
        if (ids.isEmpty()) {
            throw new ValidationException(message);
        }
    }

    private BatchTeacher createBatchTeacher(Batch batch, User teacher) {
        BatchTeacher batchTeacher = new BatchTeacher();
        batchTeacher.setBatch(batch);
        batchTeacher.setTeacher(teacher);
        return batchTeacher;
    }

    private BatchStudent createBatchStudent(Batch batch, User student) {
        BatchStudent batchStudent = new BatchStudent();
        batchStudent.setBatch(batch);
        batchStudent.setStudent(student);
        return batchStudent;
    }

    private void notifyTeachersAssigned(Batch batch, List<Long> teacherIds, Map<Long, User> teachersById) {
        if (teacherIds.isEmpty()) {
            return;
        }
        teacherIds.stream()
                .map(teachersById::get)
                .filter(Objects::nonNull)
                .forEach(teacher -> emailNotificationService.notifyTeacherAssignedToBatch(teacher, batch));
    }

    private void notifyTeachersRemoved(Batch batch, List<Long> teacherIds, Map<Long, User> teachersById) {
        if (teacherIds.isEmpty()) {
            return;
        }
        teacherIds.stream()
                .map(teachersById::get)
                .filter(Objects::nonNull)
                .forEach(teacher -> emailNotificationService.notifyTeacherRemovedFromBatch(teacher, batch));
    }

    private void notifyStudentsAssigned(
            Batch batch,
            List<Long> studentIds,
            Map<Long, User> studentsById,
            Long instituteId) {
        if (studentIds.isEmpty()) {
            return;
        }
        List<User> assignedTeachers = batchTeacherRepository.findTeachersByBatchIdAndInstituteId(batch.getId(), instituteId);
        studentIds.stream()
                .map(studentsById::get)
                .filter(Objects::nonNull)
                .forEach(student -> emailNotificationService.notifyStudentAssignedToBatch(student, batch, assignedTeachers));
    }

    private void notifyStudentsRemoved(Batch batch, List<Long> studentIds, Map<Long, User> studentsById) {
        if (studentIds.isEmpty()) {
            return;
        }
        studentIds.stream()
                .map(studentsById::get)
                .filter(Objects::nonNull)
                .forEach(student -> emailNotificationService.notifyStudentRemovedFromBatch(student, batch));
    }

    private String roleLabel(RoleType role) {
        return switch (role) {
            case TEACHER -> "Teacher";
            case STUDENT -> "Student";
            default -> "User";
        };
    }

    private String joinIds(Collection<Long> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(", "));
    }
}
