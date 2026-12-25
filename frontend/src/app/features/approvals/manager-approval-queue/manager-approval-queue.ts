
import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { ApprovalStore } from '../../../store/approval.store';
import { LucideClipboardCheck } from '@lucide/angular';

@Component({
  selector: 'app-manager-approval-queue',
  imports: [
    CommonModule,
    FormsModule,
    RouterLink,
    LucideClipboardCheck
  ],
  templateUrl: './manager-approval-queue.html',
  styleUrl: './manager-approval-queue.scss'
})
export class ManagerApprovalQueue {

  // Inject the approval store.
  readonly store = inject(ApprovalStore);

  readonly approvalConfirmationRequestId = signal<number | null>(null)
  // Tracks the request whose rejection form is currently open.
  readonly rejectingRequestId = signal<number | null>(null);

  // Stores the rejection comment.
  readonly rejectionComment = signal('');

  // Pagination state.
  readonly canGoPrevious = computed(
    () => this.store.currentPage() > 0
  );

  readonly canGoNext = computed(
    () => this.store.currentPage() + 1 < this.store.totalPages()
  );

  /**
   * Load the manager approval queue when the component is created.
   */
  constructor() {
    this.store.load();
  }

  /**
   * Load the previous page.
   */
  previousPage(): void {
    if (this.canGoPrevious()) {
      this.store.load(this.store.currentPage() - 1);
    }
  }

  /**
   * Load the next page.
   */
  nextPage(): void {
    if (this.canGoNext()) {
      this.store.load(this.store.currentPage() + 1);
    }
  }

  /**
   * Approve a purchase request.
   */
  approve(requestId: number): void {
   this.approvalConfirmationRequestId.set(requestId);
  }

  // confirm and excute the approval
  confirmApproval(): void {
    const requestId = this.approvalConfirmationRequestId();

    if(requestId === null){
      return
    }
    this.approvalConfirmationRequestId.set(null)
    this.store.approveRequest(requestId)
  }

 // Close the approval confirmation dialog.
 
cancelApproval(): void {
  this.approvalConfirmationRequestId.set(null);
}
  /**
   * Open the rejection form for a selected request.
   */
  openRejectionForm(requestId: number): void {
    this.rejectingRequestId.set(requestId);
    this.rejectionComment.set('');

    this.store.actionError.set(null);
    this.store.successMessage.set(null);
  }

  /**
   * Submit a rejection with a mandatory comment.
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
   * Refresh the current approval queue page.
   */
  refresh(): void {
    this.store.load(this.store.currentPage());
  }
}
