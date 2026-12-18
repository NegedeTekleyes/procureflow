package com.procureflow.repository;

import com.procureflow.entites.PurchaseRequest;
import com.procureflow.enums.RequestStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PurchaseRequestRepository extends JpaRepository<PurchaseRequest, Long> {

    @Query(
            value = "SELECT nextval('pr_number_seq')",
            nativeQuery = true
    )
    Long nextRequestNumberSequence();


    @Query("""
    SELECT pr
    FROM PurchaseRequest pr
    WHERE
        (
            pr.requester.id = :requesterId
            OR (
                pr.status <> com.procureflow.enums.RequestStatus.DRAFT
                AND (
                    (
                        :canViewDepartmentRequests = true
                        AND pr.department.id = :departmentId
                    )
                    OR :canViewAllRequests = true
                )
            )
        )
        AND (:status IS NULL OR pr.status = :status)
        AND (
            :search IS NULL
            OR :search = ''
            OR LOWER(pr.requestNumber)
                LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(pr.title)
                LIKE LOWER(CONCAT('%', :search, '%'))
        )
    """)
    Page<PurchaseRequest> findVisibleRequests(
            @Param("requesterId") Long requesterId,
            @Param("departmentId") Long departmentId,
            @Param("canViewDepartmentRequests") boolean canViewDepartmentRequests,
            @Param("canViewAllRequests") boolean canViewAllRequests,
            @Param("status") RequestStatus status,
            @Param("search") String search,
            Pageable pageable
    );


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
       SELECT pr
       FROM PurchaseRequest pr
       WHERE pr.id = :requestId
       """)
    Optional<PurchaseRequest> findByIdForUpdate(
            @Param("requestId") Long requestId
    );

    @Query("""
       SELECT pr
       FROM PurchaseRequest pr
       WHERE pr.status = com.procureflow.enums.RequestStatus.SUBMITTED
       AND pr.department.id = :departmentId
       AND pr.requester.id <> :managerId
       ORDER BY pr.submittedAt ASC
       """)
    Page<PurchaseRequest> findManagerApprovalQueue(
            @Param("departmentId") Long departmentId,
            @Param("managerId") Long managerId,
            Pageable pageable
    );

    @Query("""
        SELECT p
        FROM PurchaseRequest p
        WHERE p.status = com.procureflow.enums.RequestStatus.PENDING_FINANCE
        ORDER BY p.submittedAt ASC, p.id ASC
        """)
    Page<PurchaseRequest> findFinanceApprovalQueue(Pageable pageable);
}
