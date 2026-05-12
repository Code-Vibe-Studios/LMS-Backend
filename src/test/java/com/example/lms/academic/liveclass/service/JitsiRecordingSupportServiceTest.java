package com.example.lms.academic.liveclass.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.lms.academic.liveclass.config.JitsiProperties;
import org.junit.jupiter.api.Test;

class JitsiRecordingSupportServiceTest {

    @Test
    void shouldReportManagedRecordingUnsupportedForPublicMeetJitSi() {
        JitsiProperties properties = new JitsiProperties();
        properties.setDomain("meet.jit.si");

        JitsiRecordingSupportService service = new JitsiRecordingSupportService(properties);

        assertFalse(service.isManagedRecordingSupported());
    }

    @Test
    void shouldReportManagedRecordingSupportedForCustomJitsiDomain() {
        JitsiProperties properties = new JitsiProperties();
        properties.setDomain("jitsi.example.com");

        JitsiRecordingSupportService service = new JitsiRecordingSupportService(properties);

        assertTrue(service.isManagedRecordingSupported());
    }
}
