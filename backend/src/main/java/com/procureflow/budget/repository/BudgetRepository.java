package com.procureflow.budget.repository;

import com.procureflow.budget.domain.Budget;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

    Optional<Budget> findByDepartmentIdAndFiscalYear(Long departmentId,Integer fiscalYear);
    boolean existsByDepartmentIdAndFiscalYear(
            Long departmentId,
            Integer fiscalYear
    );
    @EntityGraph(attributePaths = "department")
    @Override
    Optional<Budget> findById(Long id);

    @EntityGraph(attributePaths = "department")
    @Override
    List<Budget> findAll();
    
    // for concurrency control
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
       SELECT b FROM Budget b
       WHERE b.department.id = :departmentId
       AND b.fiscalYear = :fiscalYear
       """)
    Optional<Budget> findByDepartmentAndYearForUpdate(
            @Param("departmentId") Long departmentId,
            @Param("fiscalYear") Integer fiscalYear
    );
}
