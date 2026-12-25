
import { computed, inject, Injectable, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { finalize } from 'rxjs';

import { PurchaseRequest, PurchaseRequestFilters } from '../core/models/purchase-request.model';
import { PurchaseRequestService } from '../core/services/purchase-request.service';

@Injectable({
  providedIn: 'root'
})
export class TeamRequestsStore {

  private readonly purchaseRequestService = inject(PurchaseRequestService);

  // Request data
  readonly requests = signal<PurchaseRequest[]>([]);

  // Loading and error state
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);

  // Pagination state
  readonly page = signal(0);
  readonly pageSize = signal(10);
  readonly totalElements = signal(0);
  readonly totalPages = signal(0);

  // Current search and status filters
  readonly filters = signal<PurchaseRequestFilters>({});

  // Derived state
  readonly hasRequests = computed(() => this.requests().length > 0);

  readonly hasPreviousPage = computed(() => this.page() > 0);

  readonly hasNextPage = computed(
    () => this.page() + 1 < this.totalPages()
  );

  /**
   * Loads department-visible purchase requests.
   * The backend applies role-based visibility and filtering.
   */
  load(
    page: number = this.page(),
    filters: PurchaseRequestFilters = this.filters()
  ): void {

    this.loading.set(true);
    this.error.set(null);

    this.purchaseRequestService
      .getPurchaseRequests(page, this.pageSize(), filters)
      .pipe(
        finalize(() => this.loading.set(false))
      )
      .subscribe({
        next: response => {
          this.requests.set(response.content);
          this.page.set(response.number);
          this.totalElements.set(response.totalElements);
          this.totalPages.set(response.totalPages);
          this.filters.set({ ...filters });
        },
        error: error => {
          this.error.set(this.getErrorMessage(error));
          this.requests.set([]);
          this.totalElements.set(0);
          this.totalPages.set(0);
        }
      });
  }

  /**
   * Applies search and status filters from the first page.
   */
  applyFilters(filters: PurchaseRequestFilters): void {
    this.filters.set({ ...filters });
    this.load(0, filters);
  }

  /**
   * Clears all filters and reloads the first page.
   */
  clearFilters(): void {
    const emptyFilters: PurchaseRequestFilters = {};

    this.filters.set(emptyFilters);
    this.load(0, emptyFilters);
  }

  /**
   * Reloads the current page with the current filters.
   */
  refresh(): void {
    this.load(this.page(), this.filters());
  }

  /**
   * Navigates to the previous page.
   */
  previousPage(): void {
    if (this.hasPreviousPage() && !this.loading()) {
      this.load(this.page() - 1);
    }
  }

  /**
   * Navigates to the next page.
   */
  nextPage(): void {
    if (this.hasNextPage() && !this.loading()) {
      this.load(this.page() + 1);
    }
  }

  /**
   * Converts API errors into a readable message.
   */
  private getErrorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      return error.error?.detail
        ?? error.error?.message
        ?? 'Unable to load department purchase requests. Please try again.';
    }

    return 'An unexpected error occurred while loading department requests.';
  }
}
