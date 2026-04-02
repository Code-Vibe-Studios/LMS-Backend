package com.example.lms.security.service;

import com.example.lms.common.enums.RoleType;
import com.example.lms.common.enums.Status;
import com.example.lms.user.repository.UserRepository;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username) {
        var normalizedEmail = username.trim().toLowerCase(Locale.ROOT);
        var user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        boolean instituteActive = user.getRole() == RoleType.SUPER_ADMIN
                || (user.getInstitute() != null && user.getInstitute().getStatus() == Status.ACTIVE);

        return new AuthenticatedUser(
                user.getId(),
                user.getInstitute() == null ? null : user.getInstitute().getId(),
                user.getEmail(),
                user.getPassword(),
                user.getRole(),
                user.getStatus(),
                instituteActive
        );
    }
}

