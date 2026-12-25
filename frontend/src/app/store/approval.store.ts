
import { HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';

import { ApprovalService } from '../core/services/approval.service';
import { PurchaseRequest } from '../core/models/purchase-request.model';

@Injectable({
  providedIn: 'root'
})
export class ApprovalStore {
  private readonly approvalService = inject(ApprovalService);

  // Queue data
  readonly requests = signal<PurchaseRequest[]>([]);

  // Loading and pagination state
  readonly loading = signal(false);
  readonly currentPage = signal(0);
  readonly pageSize = signal(10);
  readonly totalElements = signal(0);
  readonly totalPages = signal(0);

  // Action state
  readonly processingRequestId = signal<number | null>(null);
  readonly actionError = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  /**
   * Load the manager approval queue.
   *
   * The backend is responsible for returning only requests
   * that the authenticated manager is allowed to review.
   */
  load(page = 0): void {
    this.loading.set(true);
    this.actionError.set(null);
    this.successMessage.set(null);

    this.approvalService
      .getManagerApprovalQueue(page, this.pageSize())
      .subscribe({
        next: (response) => {
          this.requests.set(response.content);
          this.currentPage.set(response.number);
          this.pageSize.set(response.size);
          this.totalElements.set(response.totalElements);
          this.totalPages.set(response.totalPages);

          this.loading.set(false);
        },
        error: (error: unknown) => {
          this.requests.set([]);
          this.actionError.set(this.getErrorMessage(error));
          this.loading.set(false);
        }
      });
  }

  /**
   * Approve a purchase request.
   *
   * After a successful approval, reload the queue because
   * the request should no longer be awaiting manager approval.
   */
  approveRequest(requestId: number): void {
    if (this.processingRequestId() !== null) {
      return;
    }

    this.executeAction(
      requestId,
      this.approvalService.approveRequest(requestId),
      'Purchase request approved successfully.'
    );
  }

  /**
   * Reject a purchase request with a required comment.
   */
  rejectRequest(requestId: number, comment: string): void {
    const trimmedComment = comment.trim();

    if (trimmedComment.length < 5 || trimmedComment.length > 500) {
      this.actionError.set(
        'Rejection comment must be between 5 and 500 characters.'
      );
      return;
    }

    if (this.processingRequestId() !== null) {
      return;
    }

    this.executeAction(
      requestId,
      this.approvalService.rejectRequest(requestId, {
        comment: trimmedComment
      }),
      'Purchase request rejected successfully.'
    );
  }

  /**
   * Shared handler for approval and rejection actions.
   */
  private executeAction(
    requestId: number,
    action: import('rxjs').Observable<PurchaseRequest>,
    message: string
  ): void {
    this.processingRequestId.set(requestId);
    this.actionError.set(null);
    this.successMessage.set(null);

    action.subscribe({
      next: () => {
        this.processingRequestId.set(null);

        // Refresh the queue after the successful action.
        this.load(this.currentPage());

        // Keep the success message visible during the refresh.
        this.successMessage.set(message);
        },
      error: (error: unknown) => {
        this.processingRequestId.set(null);
        this.actionError.set(this.getErrorMessage(error));
      }
    });
  }

  /**
   * Extract a useful message from backend errors.
   */
  private getErrorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      return (
        error.error?.detail ||
        error.error?.message ||
        error.message ||
        'An unexpected server error occurred.'
      );
    }

    return 'An unexpected error occurred. Please try again.';
  }
}
