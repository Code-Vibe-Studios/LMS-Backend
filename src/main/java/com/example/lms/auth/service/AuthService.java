package com.example.lms.auth.service;

import com.example.lms.auth.dto.LoginRequest;
import com.example.lms.auth.dto.LoginResponse;
import com.example.lms.common.exception.UnauthorizedAccessException;
import com.example.lms.security.jwt.JwtTokenService;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.user.dto.UserResponse;
import com.example.lms.user.mapper.UserMapper;
import com.example.lms.user.service.UserService;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;
    private final UserService userService;
    private final UserMapper userMapper;

    public LoginResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.email().trim().toLowerCase(Locale.ROOT),
                        request.password()
                )
        );

        AuthenticatedUser authenticatedUser = (AuthenticatedUser) authentication.getPrincipal();
        var user = userService.getDetailedUser(authenticatedUser.id());
        String accessToken = jwtTokenService.generateAccessToken(authenticatedUser);

        log.info(
                "Login successful for userId={}, email={}, role={}",
                authenticatedUser.id(),
                authenticatedUser.email(),
                authenticatedUser.role().name()
        );

        return new LoginResponse(
                accessToken,
                "Bearer",
                userMapper.toResponse(user)
        );
    }

    public UserResponse me(AuthenticatedUser authenticatedUser) {
        if (authenticatedUser == null) {
            throw new UnauthorizedAccessException("Authentication required");
        }

        UserResponse response = userService.getCurrentUserResponse(authenticatedUser.id());
        log.debug(
                "Resolved current user for userId={}, email={}, role={}",
                response.id(),
                response.email(),
                response.role().name()
        );
        return response;
    }
}
