package com.procureflow.web.dto;

public record MeResponse(
        Long id,
        String email,
        String fullName,
        String role,
        Long departmentId
) {
}
