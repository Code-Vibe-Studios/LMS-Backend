package com.example.lms.academic.liveclass.service;

import com.example.lms.academic.liveclass.config.InternalJitsiProperties;
import com.example.lms.common.exception.UnauthorizedAccessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class InternalJitsiRequestValidator {

    public static final String SHARED_SECRET_HEADER = "X-Internal-Secret";

    private final InternalJitsiProperties internalJitsiProperties;

    public void validateSharedSecret(String presentedSecret) {
        if (!StringUtils.hasText(presentedSecret)
                || !internalJitsiProperties.getSharedSecret().equals(presentedSecret)) {
            throw new UnauthorizedAccessException("Invalid internal Jitsi shared secret");
        }
    }
}
