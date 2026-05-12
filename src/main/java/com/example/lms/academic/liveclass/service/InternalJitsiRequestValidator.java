package com.example.lms.academic.liveclass.service;

import com.example.lms.academic.liveclass.config.InternalJitsiProperties;
import com.example.lms.common.exception.UnauthorizedAccessException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class InternalJitsiRequestValidator {

    public static final String API_KEY_HEADER = "X-INTERNAL-API-KEY";

    private final InternalJitsiProperties internalJitsiProperties;

    public void validateRecordingApiKey(String presentedApiKey) {
        if (!isValidRecordingApiKey(presentedApiKey)) {
            throw new UnauthorizedAccessException("Invalid internal recording API key");
        }
    }

    public boolean isValidRecordingApiKey(String presentedApiKey) {
        String configuredApiKey = internalJitsiProperties.getRecordingApiKey();
        if (!StringUtils.hasText(configuredApiKey) || !StringUtils.hasText(presentedApiKey)) {
            return false;
        }

        byte[] configured = configuredApiKey.getBytes(StandardCharsets.UTF_8);
        byte[] presented = presentedApiKey.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(configured, presented);
    }
}
