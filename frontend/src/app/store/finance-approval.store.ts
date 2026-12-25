
import { HttpErrorResponse } from '@angular/common/http';
import { inject, Service, signal } from '@angular/core';

import { ApprovalService } from '../core/services/approval.service';
import { PurchaseRequest } from '../core/models/purchase-request.model';

@Service()
export class FinanceApprovalStore {
  private readonly approvalService = inject(ApprovalService);

  // Finance approval queue.
  readonly requests = signal<PurchaseRequest[]>([]);

  // Loading and pagination state.
  readonly loading = signal(false);
  readonly currentPage = signal(0);
  readonly pageSize = signal(10);
  readonly totalElements = signal(0);
  readonly totalPages = signal(0);

  // Approval/rejection action state.
  readonly processingRequestId = signal<number | null>(null);
  readonly actionError = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  /**
   * Retrieve requests awaiting finance approval.
   */
  load(page = 0): void {
    this.loading.set(true);
    this.actionError.set(null);

    this.approvalService
      .getFinanceApprovalQueue(page, this.pageSize())
      .subscribe({
        next: response => {
          this.requests.set(response.content);
          this.currentPage.set(response.number);
          this.pageSize.set(response.size);
          this.totalElements.set(response.totalElements);
          this.totalPages.set(response.totalPages);

          this.loading.set(false);
        },

        error: (error: unknown) => {
          this.requests.set([]);
          this.actionError.set(
            this.getErrorMessage(error)
          );
          this.loading.set(false);
        }
      });
  }

  /**
   * Approve a request through the finance workflow.
   */
  approveRequest(requestId: number): void {
    if (this.processingRequestId() !== null) {
      return;
    }

    this.executeAction(
      requestId,
      () => this.approvalService.financeApproveRequest(requestId),
      'Purchase request approved by Finance successfully.'
    );
  }

  /**
   * Reject a request with a mandatory comment.
   */
  rejectRequest(requestId: number, comment: string): void {
    const trimmedComment = comment.trim();

    if (
      trimmedComment.length < 5 ||
      trimmedComment.length > 500
    ) {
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
      () => this.approvalService.financeRejectRequest(
        requestId,
        { comment: trimmedComment }
      ),
      'Purchase request rejected by Finance successfully.'
    );
  }

  /**
   * Execute an approval or rejection action.
   */
  private executeAction(
    requestId: number,
    action: () => import('rxjs').Observable<PurchaseRequest>,
    message: string
  ): void {
    this.processingRequestId.set(requestId);
    this.actionError.set(null);
    this.successMessage.set(null);

    action().subscribe({
      next: () => {
        this.processingRequestId.set(null);

        // Refresh the queue after the decision.
        this.load(this.currentPage());

        // Keep success feedback visible after refreshing.
        this.successMessage.set(message);
      },

      error: (error: unknown) => {
        this.processingRequestId.set(null);
        this.actionError.set(
          this.getErrorMessage(error)
        );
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
