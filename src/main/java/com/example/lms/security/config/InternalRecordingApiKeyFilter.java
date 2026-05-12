package com.example.lms.security.config;

import com.example.lms.academic.liveclass.service.InternalJitsiRequestValidator;
import com.example.lms.common.response.ApiErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class InternalRecordingApiKeyFilter extends OncePerRequestFilter {

    private static final List<String> INTERNAL_API_KEY_PATHS = List.of(
            "/api/v1/internal/jitsi/recordings",
            "/api/v1/internal/debug/recordings");

    private final InternalJitsiRequestValidator internalJitsiRequestValidator;
    private final ObjectMapper objectMapper;

    public InternalRecordingApiKeyFilter(
            InternalJitsiRequestValidator internalJitsiRequestValidator,
            ObjectMapper objectMapper) {
        this.internalJitsiRequestValidator = internalJitsiRequestValidator;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return INTERNAL_API_KEY_PATHS.stream()
                .noneMatch(path -> request.getRequestURI().startsWith(path));
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String presentedApiKey = request.getHeader(InternalJitsiRequestValidator.API_KEY_HEADER);
        if (!internalJitsiRequestValidator.isValidRecordingApiKey(presentedApiKey)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getOutputStream(), ApiErrorResponse.of("Invalid internal recording API key"));
            return;
        }

        filterChain.doFilter(request, response);
    }
}
