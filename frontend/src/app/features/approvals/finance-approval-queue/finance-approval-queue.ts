
import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { FinanceApprovalStore } from '../../../store/finance-approval.store';

@Component({
  selector: 'app-finance-approval-queue',
  imports: [
    CommonModule,
    FormsModule,
    RouterLink
  ],
  templateUrl: './finance-approval-queue.html',
  styleUrl: './finance-approval-queue.scss'
})
export class FinanceApprovalQueue {
  readonly store = inject(FinanceApprovalStore);

  // Tracks the request awaiting finance approval confirmation.
  readonly approvalConfirmationRequestId = signal<number | null>(null);

  // Tracks the request whose rejection form is open.
  readonly rejectingRequestId = signal<number | null>(null);

  // Stores the finance rejection comment.
  readonly rejectionComment = signal('');

  // Pagination state derived from the store.
  readonly canGoPrevious = computed(
    () => this.store.currentPage() > 0
  );

  readonly canGoNext = computed(
    () => this.store.currentPage() + 1 < this.store.totalPages()
  );

  /**
   * Load the finance queue when the component is created.
   */
  constructor() {
    this.store.load();
  }

  /**
   * Open the in-app approval confirmation dialog.
   */
  approve(requestId: number): void {
    this.closeRejectionForm();
    this.approvalConfirmationRequestId.set(requestId);
    this.store.actionError.set(null);
    this.store.successMessage.set(null);
  }

  /**
   * Execute the finance approval after confirmation.
   */
  confirmApproval(): void {
    const requestId = this.approvalConfirmationRequestId();

    if (requestId === null) {
      return;
    }

    this.approvalConfirmationRequestId.set(null);
    this.store.approveRequest(requestId);
  }

  /**
   * Close the approval confirmation dialog.
   */
  cancelApproval(): void {
    this.approvalConfirmationRequestId.set(null);
  }

  /**
   * Open the rejection form for a selected request.
   */
  openRejectionForm(requestId: number): void {
    this.cancelApproval();
    this.rejectingRequestId.set(requestId);
    this.rejectionComment.set('');

    this.store.actionError.set(null);
    this.store.successMessage.set(null);
  }

  /**
   * Submit the finance rejection with a mandatory comment.
   */
  reject(requestId: number): void {
    const comment = this.rejectionComment().trim();

    if (comment.length < 5 || comment.length > 500) {
      this.store.actionError.set(
        'Rejection comment must be between 5 and 500 characters.'
      );
      return;
    }

    this.store.rejectRequest(requestId, comment);
    this.closeRejectionForm();
  }

  /**
   * Close and reset the rejection form.
   */
  closeRejectionForm(): void {
    this.rejectingRequestId.set(null);
    this.rejectionComment.set('');
  }

  /**
   * Load the previous queue page.
   */
  previousPage(): void {
    if (this.canGoPrevious()) {
      this.store.load(this.store.currentPage() - 1);
    }
  }

  /**
   * Load the next queue page.
   */
  nextPage(): void {
    if (this.canGoNext()) {
      this.store.load(this.store.currentPage() + 1);
    }
  }

  /**
   * Refresh the current finance queue page.
   */
  refresh(): void {
    this.store.load(this.store.currentPage());
  }
}
