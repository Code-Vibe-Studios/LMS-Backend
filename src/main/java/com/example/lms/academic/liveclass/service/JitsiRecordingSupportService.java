package com.example.lms.academic.liveclass.service;

import com.example.lms.academic.liveclass.config.JitsiProperties;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class JitsiRecordingSupportService {

    private static final String PUBLIC_MEET_JITSI_DOMAIN = "meet.jit.si";

    private final JitsiProperties jitsiProperties;

    public JitsiRecordingSupportService(JitsiProperties jitsiProperties) {
        this.jitsiProperties = jitsiProperties;
    }

    public boolean isManagedRecordingSupported() {
        return isManagedRecordingSupported(jitsiProperties.getDomain());
    }

    public boolean isManagedRecordingSupported(String jitsiDomain) {
        if (!StringUtils.hasText(jitsiDomain)) {
            return false;
        }

        return !PUBLIC_MEET_JITSI_DOMAIN.equalsIgnoreCase(jitsiDomain.trim());
    }

    public String getUnsupportedRecordingReason() {
        return getUnsupportedRecordingReason(jitsiProperties.getDomain());
    }

    public String getUnsupportedRecordingReason(String jitsiDomain) {
        return "Automatic recording requires a managed Jitsi/Jibri deployment with recording finalization integration. "
                + "Current Jitsi domain '%s' does not support the LMS recording finalize flow."
                .formatted(jitsiDomain);
    }
}
