import { computed, inject, Injectable, Service, signal } from "@angular/core";
import { PurchaseRequestService } from "../core/services/purchase-request.service";
import { PurchaseRequest, PurchaseRequestPage } from "../core/models/purchase-request.model";
import { HttpErrorResponse } from "@angular/common/http";

@Service()
export class PurchaseRequestsStore {
  private readonly purchaseRequestService = inject(PurchaseRequestService);

  // 1. Private Writable State (Internal only)
  private readonly _requests = signal<PurchaseRequest[]>([]);
  private readonly _loading = signal(false);
  private readonly _error = signal<string | null>(null);
  private readonly _page = signal(0);
  private readonly _size = signal(10);
  private readonly _totalElements = signal(0);
  private readonly _totalPages = signal(0);

  // 2. Public Read-Only State (Exposed to Components)
  readonly requests = this._requests.asReadonly();
  readonly loading = this._loading.asReadonly();
  readonly error = this._error.asReadonly();
  readonly page = this._page.asReadonly();
  readonly size = this._size.asReadonly();
  readonly totalElements = this._totalElements.asReadonly();
  readonly totalPages = this._totalPages.asReadonly();

  // 3. Derived / Computed State (Auto-updates on dependency change)
  readonly hasRequests = computed(() => this._requests().length > 0);
  readonly hasNextPage = computed(() => this._page() + 1 < this._totalPages());
  readonly hasPreviousPage = computed(() => this._page() > 0);

  // 4. Actions / Methods
  load(page: number = 0, size: number = this._size()): void {
    const safePage = Math.max(0, page);
    const safeSize = Math.max(1, size);

    this._loading.set(true);
    this._error.set(null);
    this._page.set(safePage);
    this._size.set(safeSize);

    this.purchaseRequestService.getPurchaseRequests(safePage, safeSize).subscribe({
      next: (response: PurchaseRequestPage) => {
        this._requests.set(response.content);
        this._totalElements.set(response.totalElements);
        this._totalPages.set(response.totalPages);
        this._page.set(response.number);
        this._size.set(response.size);
        this._loading.set(false);
      },
      error: (error: unknown) => {
        this._error.set(this.getErrorMessage(error));
        this._loading.set(false);
      },
    });
  }

  refresh(): void {
    this.load(this._page(), this._size());
  }

  nextPage(): void {
    if (this.hasNextPage()) {
      this.load(this._page() + 1);
    }
  }

  previousPage(): void {
    if (this.hasPreviousPage()) {
      this.load(this._page() - 1);
    }
  }

  changePageSize(size: number): void {
    this.load(0, size);
  }

  private getErrorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      const problem = error.error as { detail?: string; title?: string } | null;
      return problem?.detail ?? problem?.title ?? 'Unable to load purchase requests. Please try again.';
    }
    return 'An unexpected error occurred while loading purchase requests.';
  }
}