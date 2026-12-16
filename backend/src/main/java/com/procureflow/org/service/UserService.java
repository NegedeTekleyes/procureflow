
package com.procureflow.org.service;

import com.procureflow.audit.domain.AuditAction;
import com.procureflow.audit.domain.AuditEntityType;
import com.procureflow.audit.service.AuditService;
import com.procureflow.common.exception.BusinessRuleException;
import com.procureflow.common.exception.ConflictException;
import com.procureflow.common.exception.ResourceNotFoundException;
import com.procureflow.org.domain.Department;
import com.procureflow.org.domain.Role;
import com.procureflow.org.domain.User;
import com.procureflow.org.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final AuditService auditService;

    public UserService(
            UserRepository userRepository,
            AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional
    public User create(
            String fullName,
            String email,
            String passwordHash,
            Role role,
            Department department,
            User actor
    ) {

        String normalizedEmail = email.trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("Email already exists.");
        }

        if ((role == Role.EMPLOYEE || role == Role.MANAGER)
                && department == null) {
            throw new BusinessRuleException(
                    "Employee and Manager must belong to a department"
            );
        }

        if ((role == Role.FINANCE || role == Role.ADMIN)
                && department != null) {
            throw new BusinessRuleException(
                    "Finance and Admin users must not belong to a department"
            );
        }

        User user = new User();

        user.setFullName(fullName.trim());
        user.setEmail(normalizedEmail);
        user.setDepartment(department);
        user.setPasswordHash(passwordHash);
        user.setRole(role);

        User savedUser = userRepository.save(user);

        auditService.record(
                AuditEntityType.USER,
                savedUser.getId(),
                AuditAction.CREATE,
                null,
                null,
                actor,
                "User created",
                null
        );

        return savedUser;
    }
    @Transactional(readOnly = true)
    public  User getById(Long id){
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID:"+ id));
    }

    @Transactional(readOnly = true)
    public User getByEmail(String email){
        String normalizedEmail = email.trim().toLowerCase();
        return  userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }
    @Transactional(readOnly = true)
    public java.util.List<User> getAll(){
        return userRepository.findAll();
    }
    @Transactional
    public User update(
            Long id,
            String fullName,
            Department department,
            User actor
    ) {

        User user = getById(id);

        if ((user.getRole() == Role.EMPLOYEE
                || user.getRole() == Role.MANAGER)
                && department == null) {

            throw new BusinessRuleException(
                    "Employee and Manager must belong to a department"
            );
        }

        if ((user.getRole() == Role.FINANCE
                || user.getRole() == Role.ADMIN)
                && department != null) {

            throw new BusinessRuleException(
                    "Finance and Admin users must not belong to a department"
            );
        }

        user.setFullName(fullName.trim());
        user.setDepartment(department);

        User savedUser = userRepository.save(user);

        auditService.record(
                AuditEntityType.USER,
                savedUser.getId(),
                AuditAction.UPDATE,
                null,
                null,
                actor,
                "User information updated",
                null
        );

        return savedUser;
    }
    @Transactional
    public void disable(Long id, User actor) {

        User user = getById(id);

        user.setEnabled(false);

        userRepository.save(user);

        auditService.record(
                AuditEntityType.USER,
                user.getId(),
                AuditAction.DISABLE,
                null,
                null,
                actor,
                "User account disabled",
                null
        );
    }
    @Transactional
    public void enable(Long id, User actor) {

        User user = getById(id);

        user.setEnabled(true);

        userRepository.save(user);

        auditService.record(
                AuditEntityType.USER,
                user.getId(),
                AuditAction.ENABLE,
                null,
                null,
                actor,
                "User account enabled",
                null
        );
    }
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public User bootstrapAdmin(
            String fullName,
            String email,
            String passwordHash
    ) {
        // Bootstrap is allowed only when no user exists.
        if (userRepository.count() > 0) {
            throw new ConflictException(
                    "Initial administrator has already been created."
            );
        }

        User admin = new User();

        admin.setFullName(fullName.trim());
        admin.setEmail(email.trim().toLowerCase());
        admin.setPasswordHash(passwordHash);
        admin.setRole(Role.ADMIN);
        admin.setDepartment(null);
        admin.setEnabled(true);

        User savedAdmin = userRepository.save(admin);

        auditService.record(
                AuditEntityType.USER,
                savedAdmin.getId(),
                AuditAction.CREATE,
                null,
                null,
                savedAdmin,
                "Initial administrator created",
                null
        );

        return savedAdmin;
    }
    @Transactional
    public void resetPassword(
            Long id,
            String passwordHash,
            User actor
    ) {

        User user = getById(id);

        user.setPasswordHash(passwordHash);
        userRepository.save(user);

        auditService.record(
                AuditEntityType.USER,
                user.getId(),
                AuditAction.UPDATE,
                null,
                null,
                actor,
                "User password reset",
                null
        );
    }


}
