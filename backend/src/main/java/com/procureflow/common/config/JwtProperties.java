package com.procureflow.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.nio.charset.StandardCharsets;

@ConfigurationProperties(prefix = "procureflow.jwt")
@Validated
public record JwtProperties(

        @NotBlank
        String secret,

        @Min(1)
        long accessTtlMinutes,

        @NotBlank
        String issuer

) {
    public JwtProperties {
        if (secret != null &&
                secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException(
                    "JWT secret must contain at least 32 bytes"
            );
        }
    }
}