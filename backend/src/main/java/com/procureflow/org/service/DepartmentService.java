package com.procureflow.org.service;


import com.procureflow.audit.domain.AuditAction;
import com.procureflow.audit.domain.AuditEntityType;
import com.procureflow.audit.service.AuditService;
import com.procureflow.common.exception.ConflictException;
import com.procureflow.common.exception.ResourceNotFoundException;
import com.procureflow.org.domain.Department;
import com.procureflow.org.domain.User;
import com.procureflow.org.repository.DepartmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DepartmentService {
    private final DepartmentRepository departmentRepository;
    private final AuditService auditService;

    public  DepartmentService(DepartmentRepository departmentRepository, AuditService auditService){
        this.departmentRepository = departmentRepository;
        this.auditService = auditService;
    }

    @Transactional
    public Department create(String code, String name, User actor){
        String normalizedCode = code.trim().toUpperCase();

        if (departmentRepository.existsByCode(normalizedCode)){
            throw new ConflictException("Department code already exist.");
        }
        Department department = new Department();
        department.setCode(normalizedCode);
        department.setName(name.trim());

        Department  savedDepartment = departmentRepository.save(department);

        auditService.record(
                AuditEntityType.DEPARTMENT,
                savedDepartment.getId(),
                AuditAction.CREATE,
                null,
                null,
                actor,
                "Department created",
                null
        );
       return savedDepartment;
    }

    @Transactional(readOnly = true)
    public Department getById(Long id) {

        return departmentRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Department not found with ID: " + id
                        )
                );
    }
    @Transactional(readOnly = true)
    public java.util.List<Department> getAll() {

        return departmentRepository.findAll();
    }

    @Transactional
    public Department update(Long id, String name, User actor) {

        Department department = departmentRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Department not found with ID: " + id
                        )
                );

        department.setName(name.trim());
        Department savedDepartment = departmentRepository.save(department);
        auditService.record(
                AuditEntityType.DEPARTMENT,
                savedDepartment.getId(),
                AuditAction.UPDATE,
                null,
                null,
                actor,
                "Department updated",
                null
        );
        return savedDepartment;
    }
}
