package com.example.lms.academic.liveclass.service;

import com.example.lms.academic.liveclass.config.JitsiProperties;
import com.example.lms.academic.liveclass.dto.JitsiJoinPayloadResponse;
import com.example.lms.academic.liveclass.entity.LiveClassSession;
import com.example.lms.config.FrontendProperties;
import com.example.lms.user.entity.User;
import io.jsonwebtoken.Jwts;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class JitsiMeetingServiceImpl implements JitsiMeetingService {

    private final JitsiProperties jitsiProperties;
    private final FrontendProperties frontendProperties;
    private final JitsiRecordingSupportService jitsiRecordingSupportService;

    @Override
    public String generateRoomName(Long instituteId, Long batchId) {
        return "lms-%d-%d-%s".formatted(instituteId, batchId, UUID.randomUUID().toString().substring(0, 8));
    }

    @Override
    public JitsiJoinPayloadResponse buildTeacherPayload(LiveClassSession session, User teacher) {
        return buildPayload(session, teacher, true, true);
    }

    @Override
    public JitsiJoinPayloadResponse buildStudentPayload(LiveClassSession session, User student) {
        return buildPayload(session, student, false, true);
    }

    @Override
    public Optional<String> generateJwt(LiveClassSession session, User user, boolean moderator) {
        JitsiProperties.JwtProperties jwt = jitsiProperties.getJwt();
        if (!jwt.isEnabled()) {
            return Optional.empty();
        }
        if (!StringUtils.hasText(jwt.getAppId())
                || !StringUtils.hasText(jwt.getPrivateKey())) {
            throw new IllegalStateException("Jitsi JWT is enabled but the signing configuration is incomplete");
        }

        PrivateKey privateKey = parsePrivateKey(jwt.getPrivateKey());
        Instant now = Instant.now();
        var builder = Jwts.builder()
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(Duration.ofHours(4))))
                .claim("iss", jwt.getAppId())
                .claim("aud", "jitsi")
                .claim("sub", session.getJitsiDomain())
                .claim("room", session.getRoomName())
                .claim("moderator", moderator)
                .claim("context", Map.of(
                        "user", Map.of(
                                "name", user.getFirstName() + " " + user.getLastName(),
                                "email", user.getEmail()
                        )));

        if (StringUtils.hasText(jwt.getKeyId())) {
            builder.header().add("kid", jwt.getKeyId()).and();
        }

        return Optional.of(builder.signWith(privateKey, Jwts.SIG.RS256).compact());
    }

    @Override
    public boolean isManagedRecordingSupported() {
        return jitsiRecordingSupportService.isManagedRecordingSupported();
    }

    private JitsiJoinPayloadResponse buildPayload(
            LiveClassSession session,
            User user,
            boolean moderator,
            boolean canJoin) {
        boolean recordingEnabled = session.isAutoRecordEnabled()
                && jitsiRecordingSupportService.isManagedRecordingSupported(session.getJitsiDomain());
        Map<String, Object> configOverrides = new LinkedHashMap<>();
        String returnUrl = buildReturnUrl(session, moderator);
        configOverrides.put(
                "fileRecordingsEnabled",
                recordingEnabled && jitsiProperties.getFeatures().isFileRecordingsEnabled());
        configOverrides.put(
                "fileRecordingsServiceEnabled",
                recordingEnabled && jitsiProperties.getFeatures().isFileRecordingsServiceEnabled());
        configOverrides.put("localRecording", Map.of("disable", jitsiProperties.getFeatures().isLocalRecordingDisable()));
        configOverrides.put("recordings", Map.of("showRecordingLink", jitsiProperties.getFeatures().isShowRecordingLink()));
        configOverrides.put("returnUrl", returnUrl);
        configOverrides.put("closeUrl", returnUrl);
        configOverrides.put("recordingControl", Map.of(
                "autoRecordingEnabled", session.isAutoRecordEnabled(),
                "recordingStatus", session.getRecordingStatus().name(),
                "serverSideTriggerSupported", false
        ));

        return new JitsiJoinPayloadResponse(
                session.getId(),
                session.getJitsiDomain(),
                session.getRoomName(),
                generateJwt(session, user, moderator).orElse(null),
                user.getFirstName() + " " + user.getLastName(),
                user.getEmail(),
                user.getRole().name(),
                session.getTitle(),
                moderator,
                canJoin,
                recordingEnabled,
                session.isAutoRecordEnabled(),
                session.getRecordingStatus(),
                false,
                returnUrl,
                configOverrides
        );
    }

    private String buildReturnUrl(LiveClassSession session, boolean moderator) {
        String baseUrl = frontendProperties.getBaseUrl();
        String normalizedBaseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        String rolePath = moderator ? "/teacher/live-classes/" : "/student/live-classes/";
        return normalizedBaseUrl + rolePath + session.getId();
    }

    private PrivateKey parsePrivateKey(String rawPrivateKey) {
        try {
            String normalized = rawPrivateKey.replace("\\n", "\n")
                    .replace("-----BEGIN PRIVATE KEY-----", "")
                    .replace("-----END PRIVATE KEY-----", "")
                    .replaceAll("\\s", "");
            byte[] decoded = Base64.getDecoder().decode(normalized);
            PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(decoded);
            return KeyFactory.getInstance("RSA").generatePrivate(keySpec);
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to parse Jitsi private key", exception);
        }
    }
}
