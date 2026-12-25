
import {
  Component,
  computed,
  inject,
  signal
} from '@angular/core';
import { CommonModule, CurrencyPipe, DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';

import { TeamRequestsStore } from '../../../store/team-requests.store';
import { PurchaseRequest } from '../../../core/models/purchase-request.model';

@Component({
  selector: 'app-team-requests',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    RouterLink,
    CurrencyPipe,
    DatePipe
  ],
  templateUrl: './team-requests.html',
  styleUrl: './team-requests.scss'
})
export class TeamRequests {

  readonly store = inject(TeamRequestsStore);

  // Local filter input state
  readonly searchTerm = signal('');
  readonly selectedStatus = signal('');

  // Status options available in the purchase request workflow
  readonly statusOptions = [
    { value: 'DRAFT', label: 'Draft' },
    { value: 'SUBMITTED', label: 'Submitted' },
    { value: 'PENDING_FINANCE', label: 'Pending Finance' },
    { value: 'ORDERED', label: 'Ordered' },
    { value: 'REJECTED', label: 'Rejected' },
    { value: 'CANCELLED', label: 'Cancelled' }
  ];

  // Current page display
  readonly currentPageNumber = computed(
    () => this.store.page() + 1
  );

  constructor() {
    // Load department-visible requests when the page is created.
    this.store.load();
  }

  /**
   * Applies the selected search and status filters.
   */
  applyFilters(): void {
    this.store.applyFilters({
      search: this.searchTerm().trim() || null,
      status: this.selectedStatus() || null
    });
  }

  /**
   * Clears the search and status filters.
   */
  clearFilters(): void {
    this.searchTerm.set('');
    this.selectedStatus.set('');
    this.store.clearFilters();
  }

  /**
   * Refreshes the currently selected page.
   */
  refresh(): void {
    this.store.refresh();
  }

  /**
   * Returns a readable status label.
   */
  getStatusLabel(status: string): string {
    return this.statusOptions.find(
      option => option.value === status
    )?.label ?? status.replaceAll('_', ' ');
  }

  /**
   * Returns a CSS class based on request status.
   */
  getStatusClass(status: string): string {
    return `status-${status.toLowerCase().replaceAll('_', '-')}`;
  }

  /**
   * Track request rows by their unique ID.
   */
  trackRequest(
    _index: number,
    request: PurchaseRequest
  ): number {
    return request.id;
  }
}
