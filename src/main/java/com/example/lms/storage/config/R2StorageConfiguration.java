package com.example.lms.storage.config;

import java.net.URI;
import java.time.Duration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.Assert;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Configuration
@Slf4j
@ConditionalOnProperty(prefix = "app.storage", name = "provider", havingValue = "r2", matchIfMissing = true)
public class R2StorageConfiguration {

    @Bean
    public S3Client s3Client(StorageProperties storageProperties) {
        StorageProperties.R2Properties r2 = storageProperties.getR2();
        validateR2Endpoint(r2.getEndpoint());
        return S3Client.builder()
                .endpointOverride(URI.create(r2.getEndpoint()))
                .region(Region.of(r2.getRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(r2.getAccessKey(), r2.getSecretKey())))
                .overrideConfiguration(clientOverrideConfiguration(r2))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(r2.isPathStyleAccessEnabled())
                        .build())
                .build();
    }

    @Bean
    public S3Presigner s3Presigner(StorageProperties storageProperties) {
        StorageProperties.R2Properties r2 = storageProperties.getR2();
        validateR2Endpoint(r2.getEndpoint());
        return S3Presigner.builder()
                .endpointOverride(URI.create(r2.getEndpoint()))
                .region(Region.of(r2.getRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(r2.getAccessKey(), r2.getSecretKey())))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(r2.isPathStyleAccessEnabled())
                        .build())
                .build();
    }

    private ClientOverrideConfiguration clientOverrideConfiguration(StorageProperties.R2Properties r2) {
        return ClientOverrideConfiguration.builder()
                .apiCallTimeout(Duration.ofSeconds(r2.getApiCallTimeoutSeconds()))
                .build();
    }

    private void validateR2Endpoint(String endpoint) {
        Assert.hasText(endpoint, "Cloudflare R2 endpoint must be configured");
        URI uri = URI.create(endpoint.trim());
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new IllegalArgumentException("Cloudflare R2 endpoint host is invalid");
        }
        if (!"https".equalsIgnoreCase(uri.getScheme())) {
            log.warn("Cloudflare R2 endpoint is configured without HTTPS. Use HTTPS in production. endpoint={}", endpoint);
        }
    }
}
