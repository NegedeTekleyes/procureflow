
package com.procureflow.web.dto;

public record LoginResponse(
        String accessToken,
        long expiresInSeconds,
        Long userId,
        String email,
        String fullName,
        String role,
        Long departmentId
) {}
