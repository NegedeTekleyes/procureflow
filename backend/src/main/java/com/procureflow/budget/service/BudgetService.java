
package com.procureflow.budget.service;

import com.procureflow.audit.domain.AuditAction;
import com.procureflow.audit.domain.AuditEntityType;
import com.procureflow.audit.service.AuditService;
import com.procureflow.budget.domain.Budget;
import com.procureflow.budget.repository.BudgetRepository;
import com.procureflow.common.exception.BusinessRuleException;
import com.procureflow.common.exception.ConflictException;
import com.procureflow.common.exception.ResourceNotFoundException;
import com.procureflow.org.domain.Department;
import com.procureflow.org.domain.User;
import com.procureflow.org.service.DepartmentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final DepartmentService departmentService;
    private final AuditService auditService;

    public BudgetService(
            BudgetRepository budgetRepository,
            DepartmentService departmentService,
            AuditService auditService
    ) {
        this.budgetRepository = budgetRepository;
        this.departmentService = departmentService;
        this.auditService = auditService;
    }

    @Transactional
    public Budget create(
            Long departmentId,
            Integer fiscalYear,
            BigDecimal allocatedAmount,
            User actor
    ) {

        if (fiscalYear == null
                || fiscalYear < 2000
                || fiscalYear > 2100) {
            throw new BusinessRuleException(
                    "Invalid fiscal year"
            );
        }

        if (allocatedAmount == null
                || allocatedAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException(
                    "Allocated amount must be greater than zero"
            );
        }

        if (budgetRepository.existsByDepartmentIdAndFiscalYear(
                departmentId, fiscalYear)) {
            throw new ConflictException(
                    "Budget already exists for this department and year"
            );
        }

        Department department =
                departmentService.getById(departmentId);

        Budget budget = new Budget();

        budget.setDepartment(department);
        budget.setFiscalYear(fiscalYear);
        budget.setAllocatedAmount(allocatedAmount);
        budget.setSpentAmount(BigDecimal.ZERO);

        Budget savedBudget = budgetRepository.save(budget);

        auditService.record(
                AuditEntityType.BUDGET,
                savedBudget.getId(),
                AuditAction.CREATE,
                null,
                null,
                actor,
                "Department budget created",
                null
        );

        return savedBudget;
    }

    @Transactional(readOnly = true)
    public Budget getById(Long id) {

        return budgetRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Budget not found with ID: " + id
                        )
                );
    }
    @Transactional(readOnly = true)
    public Budget getByDepartmentAndYear(
            Long departmentId,
            Integer fiscalYear
    ) {

        return budgetRepository
                .findByDepartmentIdAndFiscalYear(departmentId, fiscalYear)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Budget not found for this department and year"
                        )
                );
    }
    @Transactional(readOnly = true)
    public java.util.List<Budget> getAll() {

        return budgetRepository.findAll();
    }
    @Transactional
    public Budget updateAllocation(
            Long id,
            BigDecimal newAllocatedAmount,
            User actor
    ) {

        Budget budget = getById(id);

        if (newAllocatedAmount == null
                || newAllocatedAmount.compareTo(BigDecimal.ZERO) <= 0) {

            throw new BusinessRuleException(
                    "Allocated amount must be greater than zero"
            );
        }

        if (newAllocatedAmount.compareTo(
                budget.getSpentAmount()) < 0) {

            throw new BusinessRuleException(
                    "Allocated amount cannot be less than spent amount"
            );
        }

        budget.setAllocatedAmount(newAllocatedAmount);

        Budget savedBudget = budgetRepository.save(budget);

        auditService.record(
                AuditEntityType.BUDGET,
                savedBudget.getId(),
                AuditAction.UPDATE,
                null,
                null,
                actor,
                "Budget allocation updated",
                null
        );

        return savedBudget;
    }

    @Transactional
    public Budget deduct(
            Long departmentId,
            Integer fiscalYear,
            BigDecimal amount,
            User actor
    ) {

        if (amount == null
                || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException(
                    "Deduction amount must be greater than zero"
            );
        }

        Budget budget = budgetRepository
                .findByDepartmentAndYearForUpdate(
                        departmentId,
                        fiscalYear
                )
                .orElseThrow(() ->
                        new BusinessRuleException(
                                "No budget exists for this department and fiscal year",
                                "PF-BUD-422-NO-BUDGET"
                        )
                );

        if (budget.getRemainingAmount().compareTo(amount) < 0) {
            throw new BusinessRuleException(
                    "Insufficient remaining budget",
                    "PF-BUD-422-INSUFFICIENT"
            );
        }

        BigDecimal newSpentAmount =
                budget.getSpentAmount().add(amount);

        budget.setSpentAmount(newSpentAmount);

        Budget savedBudget = budgetRepository.save(budget);

        auditService.record(
                AuditEntityType.BUDGET,
                savedBudget.getId(),
                AuditAction.DEDUCT,
                null,
                null,
                actor,
                "Budget deducted for approved purchase request",
                null
        );

        return savedBudget;
    }

}
