package com.procureflow.web.dto;

public record UserResponse(Long id,
                           String email,
                           String fullName,
                           String role,
                           Long departmentId,
                           boolean enabled) {
}
