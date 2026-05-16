package com.example.lms.profile.service;

import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.common.exception.UnauthorizedAccessException;
import com.example.lms.common.exception.ValidationException;
import com.example.lms.config.FrontendProperties;
import com.example.lms.notification.email.EmailService;
import com.example.lms.profile.dto.ChangePasswordRequest;
import com.example.lms.profile.dto.ProfileResponse;
import com.example.lms.profile.dto.UpdateProfileRequest;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.user.entity.User;
import com.example.lms.user.repository.UserRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class ProfileService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final FrontendProperties frontendProperties;
    private final Optional<EmailService> emailService;

    @Transactional(readOnly = true)
    public ProfileResponse getMyProfile(AuthenticatedUser authenticatedUser) {
        User user = resolveAuthenticatedUser(authenticatedUser);
        return toProfileResponse(user);
    }

    public ProfileResponse updateMyProfile(AuthenticatedUser authenticatedUser, UpdateProfileRequest request) {
        User user = resolveAuthenticatedUser(authenticatedUser);
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        User savedUser = userRepository.save(user);
        log.info("Profile updated for userId={} role={}", savedUser.getId(), savedUser.getRole());
        return toProfileResponse(savedUser);
    }

    public void changePassword(AuthenticatedUser authenticatedUser, ChangePasswordRequest request) {
        User user = resolveAuthenticatedUser(authenticatedUser);
        validatePasswordChangeRequest(user, request);

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        User savedUser = userRepository.save(user);
        log.info("Password changed for userId={} role={}", savedUser.getId(), savedUser.getRole());
        notifyPasswordChanged(savedUser);
    }

    private void validatePasswordChangeRequest(User user, ChangePasswordRequest request) {
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new ValidationException("New password and confirm password do not match");
        }
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new ValidationException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw new ValidationException("New password cannot be same as current password");
        }
    }

    private User resolveAuthenticatedUser(AuthenticatedUser authenticatedUser) {
        if (authenticatedUser == null || authenticatedUser.id() == null) {
            throw new UnauthorizedAccessException("Authentication required");
        }
        return userRepository.findDetailedById(authenticatedUser.id())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private void notifyPasswordChanged(User user) {
        if (emailService.isEmpty()) {
            return;
        }
        if (!StringUtils.hasText(user.getEmail())) {
            log.warn("Skipping password-changed email because user email is missing userId={}", user.getId());
            return;
        }

        Runnable sendTask = () -> {
            String body = """
                    Hello %s %s,

                    Your LMS account password was changed successfully.

                    LMS URL: %s

                    If you did not perform this change, please contact your LMS administrator immediately.

                    Regards,
                    LMS Team
                    """.formatted(
                    safeValue(user.getFirstName()),
                    safeValue(user.getLastName()),
                    frontendProperties.getBaseUrl()
            );
            emailService.get().sendEmail(user.getEmail(), "LMS Password Changed", body);
        };

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    sendTask.run();
                }
            });
        } else {
            sendTask.run();
        }
    }

    private ProfileResponse toProfileResponse(User user) {
        return new ProfileResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.getStatus(),
                user.getInstitute() == null ? null : user.getInstitute().getId(),
                user.getInstitute() == null ? null : user.getInstitute().getName(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }

    private String safeValue(String value) {
        return StringUtils.hasText(value) ? value.trim() : "";
    }
}
