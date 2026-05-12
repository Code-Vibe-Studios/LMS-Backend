package com.example.lms.academic.liveclass.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "lms.internal")
public class InternalJitsiProperties {

    @NotBlank
    private String recordingApiKey;
}
