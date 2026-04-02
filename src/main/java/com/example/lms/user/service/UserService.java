package com.example.lms.user.service;

import com.example.lms.common.exception.ConflictException;
import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.institute.entity.Institute;
import com.example.lms.institute.service.InstituteService;
import com.example.lms.user.dto.CreateInstituteAdminRequest;
import com.example.lms.user.dto.UpdateProfileRequest;
import com.example.lms.user.dto.UserResponse;
import com.example.lms.user.entity.User;
import com.example.lms.user.mapper.UserMapper;
import com.example.lms.user.repository.UserRepository;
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

    public UserResponse createInstituteAdmin(CreateInstituteAdminRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("User email already exists");
        }

        Institute institute = instituteService.getInstituteEntity(request.instituteId());
        User user = userMapper.toInstituteAdmin(request, institute, passwordEncoder.encode(request.password()));
        return userMapper.toResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public User getDetailedUser(Long userId) {
        return userRepository.findDetailedById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @Transactional(readOnly = true)
    public User getByEmail(String email) {
        return userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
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
}
