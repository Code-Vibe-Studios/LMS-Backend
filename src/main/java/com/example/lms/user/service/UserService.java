package com.example.lms.user.service;

import com.example.lms.common.enums.RoleType;
import com.example.lms.common.exception.ConflictException;
import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.institute.entity.Institute;
import com.example.lms.institute.service.InstituteService;
import com.example.lms.notification.email.EmailNotificationService;
import com.example.lms.user.dto.CreateInstituteAdminRequest;
import com.example.lms.user.dto.CreateManagerRequest;
import com.example.lms.user.dto.CreateStudentRequest;
import com.example.lms.user.dto.CreateTeacherRequest;
import com.example.lms.user.dto.UpdateProfileRequest;
import com.example.lms.user.dto.UpdateUserStatusRequest;
import com.example.lms.user.dto.UserResponse;
import com.example.lms.user.entity.User;
import com.example.lms.user.mapper.UserMapper;
import com.example.lms.user.repository.UserRepository;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final InstituteService instituteService;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final EmailNotificationService emailNotificationService;

    public UserResponse createInstituteAdmin(CreateInstituteAdminRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        ensureEmailAvailable(normalizedEmail);

        Institute institute = instituteService.getInstituteEntity(request.instituteId());
        User user = userMapper.toInstituteAdmin(request, institute, passwordEncoder.encode(request.password()));
        User savedUser = userRepository.save(user);
        emailNotificationService.notifyUserCreated(savedUser, request.password());
        return userMapper.toResponse(savedUser);
    }

    public UserResponse createTeacher(Long instituteId, CreateTeacherRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        ensureEmailAvailable(normalizedEmail);

        Institute institute = instituteService.getInstituteEntity(instituteId);
        User user = userMapper.toTeacher(request, institute, passwordEncoder.encode(request.password()));
        User savedUser = userRepository.save(user);
        emailNotificationService.notifyUserCreated(savedUser, request.password());
        return userMapper.toResponse(savedUser);
    }

    public UserResponse createManager(Long instituteId, CreateManagerRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        ensureEmailAvailable(normalizedEmail);

        Institute institute = instituteService.getInstituteEntity(instituteId);
        User user = userMapper.toManager(request, institute, passwordEncoder.encode(request.password()));
        User savedUser = userRepository.save(user);
        emailNotificationService.notifyUserCreated(savedUser, request.password());
        return userMapper.toResponse(savedUser);
    }

    public UserResponse createStudent(Long instituteId, CreateStudentRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        ensureEmailAvailable(normalizedEmail);

        Institute institute = instituteService.getInstituteEntity(instituteId);
        User user = userMapper.toStudent(request, institute, passwordEncoder.encode(request.password()));
        User savedUser = userRepository.save(user);
        emailNotificationService.notifyUserCreated(savedUser, request.password());
        return userMapper.toResponse(savedUser);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getTeachers(Long instituteId) {
        return userRepository.findAllByInstitute_IdAndRoleOrderByCreatedAtDesc(instituteId, RoleType.TEACHER)
                .stream()
                .map(userMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getStudents(Long instituteId) {
        return userRepository.findAllByInstitute_IdAndRoleOrderByCreatedAtDesc(instituteId, RoleType.STUDENT)
                .stream()
                .map(userMapper::toResponse)
                .toList();
    }

    public UserResponse updateTeacherStatus(Long instituteId, Long teacherId, UpdateUserStatusRequest request) {
        User teacher = getInstituteUserByRole(instituteId, teacherId, RoleType.TEACHER);
        var previousStatus = teacher.getStatus();
        teacher.setStatus(request.status());
        User savedTeacher = userRepository.save(teacher);
        if (previousStatus != request.status()) {
            emailNotificationService.notifyUserStatusChanged(savedTeacher, request.status());
        }
        return userMapper.toResponse(savedTeacher);
    }

    @Transactional(readOnly = true)
    public User getInstituteTeacherEntity(Long instituteId, Long teacherId) {
        return getInstituteUserByRole(instituteId, teacherId, RoleType.TEACHER);
    }

    @Transactional(readOnly = true)
    public User getInstituteStudentEntity(Long instituteId, Long studentId) {
        return getInstituteUserByRole(instituteId, studentId, RoleType.STUDENT);
    }

    @Transactional(readOnly = true)
    public User getDetailedUser(Long userId) {
        return userRepository.findDetailedById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @Transactional(readOnly = true)
    public User getByEmail(String email) {
        return userRepository.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUserResponse(Long userId) {
        return userMapper.toResponse(getDetailedUser(userId));
    }

    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = getDetailedUser(userId);
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setPhone(request.phone().trim());
        return userMapper.toResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public long countByRole(RoleType role) {
        return userRepository.countByRole(role);
    }

    @Transactional(readOnly = true)
    public long countByInstituteAndRole(Long instituteId, RoleType role) {
        return userRepository.countByInstitute_IdAndRole(instituteId, role);
    }

    private void ensureEmailAvailable(String normalizedEmail) {
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("User email already exists");
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private User getInstituteUserByRole(Long instituteId, Long userId, RoleType role) {
        return userRepository.findByIdAndInstitute_IdAndRole(userId, instituteId, role)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
