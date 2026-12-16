
package com.procureflow.request.service;

import com.procureflow.org.domain.Role;
import com.procureflow.org.domain.User;
import com.procureflow.request.domain.PurchaseRequest;
import com.procureflow.request.domain.RequestStatus;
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

    private boolean sameId(Long first, Long second) {
        return first != null && first.equals(second);
    }
}
