
package com.procureflow.controller;

import com.procureflow.common.exception.ResourceNotFoundException;
import com.procureflow.org.domain.Department;
import com.procureflow.org.domain.User;
import com.procureflow.org.repository.DepartmentRepository;
import com.procureflow.org.service.UserService;
import com.procureflow.common.config.JwtProperties;
import com.procureflow.web.dto.CreateUserRequest;
import com.procureflow.web.dto.ResetPasswordRequest;
import com.procureflow.web.dto.UpdateUserRequest;
import com.procureflow.web.dto.UserResponse;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;

    public UserController(
            UserService userService,
            DepartmentRepository departmentRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userService = userService;
        this.departmentRepository = departmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping
    public ResponseEntity<UserResponse> createUser(
            @Valid @RequestBody CreateUserRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {

        Long actorId = Long.valueOf(jwt.getSubject());

        User actor = userService.getById(actorId);

        Department department = null;

        if (request.departmentId() != null) {
            department = departmentRepository.findById(request.departmentId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Department not found")
                    );
        }

        String passwordHash =
                passwordEncoder.encode(request.password());

        User savedUser = userService.create(
                request.fullName(),
                request.email(),
                passwordHash,
                request.role(),
                department,
                actor
        );

        UserResponse response = new UserResponse(
                savedUser.getId(),
                savedUser.getFullName(),
                savedUser.getEmail(),
                savedUser.getRole().name(),
                savedUser.getDepartment() != null
                        ? savedUser.getDepartment().getId()
                        : null,
                savedUser.getEnabled()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    @GetMapping
    public ResponseEntity<List<UserResponse>> getAllUsers() {

        List<UserResponse> users = userService.getAll()
                .stream()
                .map(this::toResponse)
                .toList();

        return ResponseEntity.ok(users);
    }

    private UserResponse toResponse(User user) {

        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().name(),
                user.getDepartment() != null
                        ? user.getDepartment().getId()
                        : null,
                Boolean.TRUE.equals(user.getEnabled())
        );
    }
    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(
            @PathVariable Long id
    ) {
        User user = userService.getById(id);

        return ResponseEntity.ok(toResponse(user));
    }
    @PutMapping("/{id}")
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long actorId = Long.valueOf(jwt.getSubject());
        User actor = userService.getById(actorId);

        Department department = null;

        if (request.departmentId() != null) {
            department = departmentRepository.findById(request.departmentId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Department not found")
                    );
        }

        User updatedUser = userService.update(
                id,
                request.fullName(),
                department,
                actor
        );

        return ResponseEntity.ok(toResponse(updatedUser));
    }
    @PatchMapping("/{id}/disable")
    public ResponseEntity<Void> disableUser(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long actorId = Long.valueOf(jwt.getSubject());
        User actor = userService.getById(actorId);

        userService.disable(id, actor);

        return ResponseEntity.noContent().build();
    }
    @PatchMapping("/{id}/enable")
    public ResponseEntity<Void> enableUser(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long actorId = Long.valueOf(jwt.getSubject());
        User actor = userService.getById(actorId);

        userService.enable(id, actor);

        return ResponseEntity.noContent().build();
    }
    @PostMapping("/{id}/reset-password")
    public ResponseEntity<Void> resetPassword(
            @PathVariable Long id,
            @Valid @RequestBody ResetPasswordRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long actorId = Long.valueOf(jwt.getSubject());
        User actor = userService.getById(actorId);

        String passwordHash =
                passwordEncoder.encode(request.newPassword());

        userService.resetPassword(id, passwordHash, actor);

        return ResponseEntity.noContent().build();
    }
}
