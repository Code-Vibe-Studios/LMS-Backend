package com.example.lms.academic.liveclass.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "jitsi")
public class JitsiProperties {

    @NotBlank
    private String domain;

    @Valid
    private final JwtProperties jwt = new JwtProperties();

    @Valid
    private final FeatureProperties features = new FeatureProperties();

    @Getter
    @Setter
    public static class JwtProperties {

        private boolean enabled;

        private String appId;

        private String keyId;

        private String privateKey;
    }

    @Getter
    @Setter
    public static class FeatureProperties {

        private boolean fileRecordingsEnabled = true;

        private boolean fileRecordingsServiceEnabled = true;

        private boolean localRecordingDisable = true;

        private boolean showRecordingLink = false;
    }
}
