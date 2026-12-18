
package com.procureflow.service;

import com.procureflow.enums.Role;
import com.procureflow.entites.User;
import com.procureflow.entites.PurchaseRequest;
import com.procureflow.enums.RequestStatus;
import org.springframework.stereotype.Component;

@Component
public class RequestAccessPolicy {

    public boolean canView(User user, PurchaseRequest request) {

        if (!isActive(user) || request == null) {
            return false;
        }

        // The owner can view their own request in any status.
        if (sameId(user.getId(), request.getRequester().getId())) {
            return true;
        }

        // Drafts are visible only to their owner.
        if (request.getStatus() == RequestStatus.DRAFT) {
            return false;
        }

        Role role = user.getRole();

        if (role == Role.MANAGER) {
            return sameDepartment(user, request);
        }

        if (role == Role.FINANCE || role == Role.ADMIN) {
            return true;
        }

        return false;
    }

    public boolean canEdit(
            User user,
            PurchaseRequest request
    ) {

        if (!isActive(user) || request == null) {
            return false;
        }

        // Only the original requester can edit their draft.
        return request.getStatus() == RequestStatus.DRAFT
                && sameId(
                user.getId(),
                request.getRequester().getId()
        );
    }

    private boolean isActive(User user) {
        return user != null
                && Boolean.TRUE.equals(user.getEnabled())
                && user.getRole() != null;
    }

    private boolean sameDepartment(
            User user,
            PurchaseRequest request
    ) {

        return user.getDepartment() != null
                && request.getDepartment() != null
                && sameId(
                user.getDepartment().getId(),
                request.getDepartment().getId()
        );
    }
    public boolean canManagerApprove(User user, PurchaseRequest request) {

        if (!isActive(user) || request == null) {
            return false;
        }

        // Only managers can approve requests.
        if (user.getRole() != Role.MANAGER) {
            return false;
        }

        // Managers must belong to the same department.
        if (!sameDepartment(user, request)) {
            return false;
        }

        // A manager cannot approve their own request.
        if (sameId(user.getId(), request.getRequester().getId())) {
            return false;
        }

        // Only submitted requests can be approved.
        return request.getStatus() == RequestStatus.SUBMITTED;
    }


    public boolean canFinanceApprove(User user, PurchaseRequest request) {

        if (!isActive(user) || request == null) {
            return false;
        }

        // Only FINANCE users can approve.
        if (user.getRole() != Role.FINANCE) {
            return false;
        }

        // Finance cannot approve their own request.
        if (sameId(user.getId(), request.getRequester().getId())) {
            return false;
        }

        // Only pending finance requests can be approved.
        return request.getStatus() == RequestStatus.PENDING_FINANCE;
    }


    public boolean canManagerReject(User user, PurchaseRequest request) {
        return canManagerApprove(user, request);
    }

    public boolean canFinanceReject(User user, PurchaseRequest request) {
        return canFinanceApprove(user, request);
    }
    private boolean sameId(Long first, Long second) {
        return first != null && first.equals(second);
    }
}
