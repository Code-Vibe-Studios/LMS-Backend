package com.example.lms.auth.service;

import com.example.lms.auth.dto.AuthMeResponse;
import com.example.lms.auth.dto.LoginRequest;
import com.example.lms.auth.dto.LoginResponse;
import com.example.lms.security.jwt.JwtTokenService;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.user.mapper.UserMapper;
import com.example.lms.user.service.UserService;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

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
        return new LoginResponse(
                jwtTokenService.generateAccessToken(authenticatedUser),
                "Bearer",
                userMapper.toResponse(user)
        );
    }

    public AuthMeResponse me(Long userId) {
        return new AuthMeResponse(userService.getCurrentUserResponse(userId));
    }
}

