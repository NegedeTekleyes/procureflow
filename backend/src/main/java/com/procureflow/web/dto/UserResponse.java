package com.procureflow.web.dto;

public record UserResponse(
        Long id,
        String fullName,
        String email,
        String role,
        Long departmentId,
        boolean enabled
) {
}