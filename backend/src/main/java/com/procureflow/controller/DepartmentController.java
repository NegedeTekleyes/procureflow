
package com.procureflow.controller;

import com.procureflow.org.domain.Department;
import com.procureflow.org.domain.User;
import com.procureflow.org.service.DepartmentService;
import com.procureflow.org.service.UserService;
import com.procureflow.web.dto.CreateDepartmentRequest;
import com.procureflow.web.dto.DepartmentResponse;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/departments")
public class DepartmentController {

    private final DepartmentService departmentService;
    private final UserService userService;

    public DepartmentController(
            DepartmentService departmentService,
            UserService userService
    ) {
        this.departmentService = departmentService;
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<DepartmentResponse> createDepartment(
            @Valid @RequestBody CreateDepartmentRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {

        Long actorId = Long.valueOf(jwt.getSubject());
        User actor = userService.getById(actorId);

        Department department = departmentService.create(
                request.code(),
                request.name(),
                actor
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toResponse(department));
    }

    @GetMapping
    public ResponseEntity<List<DepartmentResponse>> getAllDepartments() {

        List<DepartmentResponse> departments =
                departmentService.getAll()
                        .stream()
                        .map(this::toResponse)
                        .toList();

        return ResponseEntity.ok(departments);
    }

    @GetMapping("/{id}")
    public ResponseEntity<DepartmentResponse> getDepartment(
            @PathVariable Long id
    ) {

        Department department = departmentService.getById(id);

        return ResponseEntity.ok(toResponse(department));
    }

    private DepartmentResponse toResponse(Department department) {

        return new DepartmentResponse(
                department.getId(),
                department.getCode(),
                department.getName()
        );
    }
}
