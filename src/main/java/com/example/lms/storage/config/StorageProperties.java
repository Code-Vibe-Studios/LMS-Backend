package com.example.lms.storage.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app.storage")
public class StorageProperties {

    @NotBlank
    private String provider = "r2";

    @Valid
    private final R2Properties r2 = new R2Properties();

    @Valid
    private final ContentProperties content = new ContentProperties();

    @Getter
    @Setter
    public static class R2Properties {

        @NotBlank
        private String endpoint;

        @NotBlank
        private String region;

        @NotBlank
        private String bucket;

        @NotBlank
        private String accessKey;

        @NotBlank
        private String secretKey;

        private String publicDevUrl;

        private boolean pathStyleAccessEnabled = true;

        @Positive
        private long presignedUploadExpirySeconds = 900;

        @Positive
        private long presignedDownloadExpirySeconds = 300;

        @Positive
        private long maxPresignedExpirySeconds = 3600;

        @Positive
        private int apiCallTimeoutSeconds = 30;
    }

    @Getter
    @Setter
    public static class ContentProperties {

        @NotEmpty
        private Set<String> allowedDocumentMimeTypes = Set.of(
                "application/pdf",
                "application/msword",
                "application/vnd.ms-powerpoint",
                "application/vnd.ms-excel",
                "text/plain",
                "application/zip");

        @Positive
        private long maxVideoSize = 524288000L;

        @Positive
        private long maxImageSize = 10485760L;

        @Positive
        private long maxDocumentSize = 20971520L;
    }
}
