
package com.procureflow.workflow.service;

import com.procureflow.common.exception.ConflictException;
import com.procureflow.request.domain.RequestStatus;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class TransitionRules {

    public boolean canTransition(
            RequestStatus currentStatus,
            RequestStatus newStatus) {

        if (currentStatus == null || newStatus == null) {
            return false;
        }

        return switch (currentStatus) {

            case DRAFT ->
                    Set.of(
                            RequestStatus.SUBMITTED,
                            RequestStatus.CANCELLED
                    ).contains(newStatus);

            case SUBMITTED ->
                    Set.of(
                            RequestStatus.PENDING_FINANCE,
                            RequestStatus.ORDERED,
                            RequestStatus.REJECTED,
                            RequestStatus.CANCELLED
                    ).contains(newStatus);

            case PENDING_FINANCE ->
                    Set.of(
                            RequestStatus.ORDERED,
                            RequestStatus.REJECTED
                    ).contains(newStatus);

            case ORDERED, REJECTED, CANCELLED -> false;
        };
    }

    public void requireTransition(
            RequestStatus currentStatus,
            RequestStatus newStatus) {

        if (!canTransition(currentStatus, newStatus)) {
            throw new ConflictException(
                    "Invalid request status transition: "
                            + currentStatus + " -> " + newStatus
            );
        }
    }
}
