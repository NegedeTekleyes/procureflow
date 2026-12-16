
package com.procureflow.controller;

import com.procureflow.web.dto.BootstrapAdminRequest;
import com.procureflow.web.dto.UserResponse;
import com.procureflow.org.domain.User;
import com.procureflow.org.service.UserService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class BootstrapController {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    public BootstrapController(
            UserService userService,
            PasswordEncoder passwordEncoder
    ) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/bootstrap-admin")
    public ResponseEntity<UserResponse> bootstrapAdmin(
            @Valid @RequestBody BootstrapAdminRequest request
    ) {

        String passwordHash = passwordEncoder.encode(request.password());

        User admin = userService.bootstrapAdmin(
                request.fullName(),
                request.email(),
                passwordHash
        );

        UserResponse response = new UserResponse(
                admin.getId(),
                admin.getEmail(),
                admin.getFullName(),
                admin.getRole().name(),
                admin.getDepartment() != null ? admin.getDepartment().getId():null,
                Boolean.TRUE.equals(admin.getEnabled())
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
