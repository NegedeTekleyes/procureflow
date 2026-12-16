package com.procureflow.web.dto;

public record RefreshResponse(
        String accessToken,
        long expiresInSeconds
) {
}
