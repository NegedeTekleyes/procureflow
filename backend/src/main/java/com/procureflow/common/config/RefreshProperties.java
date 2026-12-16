
package com.procureflow.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;

@ConfigurationProperties(prefix = "procureflow.refresh")
@Validated
public record RefreshProperties(

        @Min(1)
        long ttlDays

) {
}
