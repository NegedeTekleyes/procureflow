
import { Injectable, computed, inject, signal } from '@angular/core';

import {
  AuditLog,
  AuditLogFilters,
  AuditLogPage
} from '../core/models/audit-log.model';

import { AuditLogService } from '../core/services/audit-log.service';

@Injectable({
  providedIn: 'root'
})
export class AuditLogsStore {

  private readonly auditLogService = inject(AuditLogService);

  // Audit log records currently displayed.
  private readonly _auditLogs = signal<AuditLog[]>([]);

  // Pagination information.
  private readonly _totalElements = signal(0);
  private readonly _totalPages = signal(0);
  private readonly _currentPage = signal(0);
  private readonly _pageSize = signal(10);

  // UI state.
  private readonly _loading = signal(false);
  private readonly _error = signal<string | null>(null);

  // Active filters.
  private readonly _filters = signal<AuditLogFilters>({});

  // Public read-only signals.
  readonly auditLogs = this._auditLogs.asReadonly();

  readonly totalElements = this._totalElements.asReadonly();
  readonly totalPages = this._totalPages.asReadonly();
  readonly currentPage = this._currentPage.asReadonly();
  readonly pageSize = this._pageSize.asReadonly();

  readonly loading = this._loading.asReadonly();
  readonly error = this._error.asReadonly();

  readonly filters = this._filters.asReadonly();

  readonly hasAuditLogs = computed(
    () => this._auditLogs().length > 0
  );

  /**
   * Load audit logs from the backend.
   */
  loadAuditLogs(): void {

    this._loading.set(true);
    this._error.set(null);

    const requestFilters: AuditLogFilters = {
      ...this._filters(),
      page: this._currentPage(),
      size: this._pageSize()
    };

    this.auditLogService.getAuditLogs(requestFilters).subscribe({

      next: (response: AuditLogPage) => {

        this._auditLogs.set(response.content);

        this._totalElements.set(response.totalElements);
        this._totalPages.set(response.totalPages);

        this._currentPage.set(response.number);
        this._pageSize.set(response.size);

        this._loading.set(false);
      },

      error: (error) => {

        console.error('Failed to load audit logs:', error);

        this._error.set(
          error.error?.detail ||
          error.error?.message ||
          'Unable to load audit logs. Please try again.'
        );

        this._loading.set(false);
      }

    });
  }

  /**
   * Apply filters and reload from the first page.
   */
  applyFilters(filters: AuditLogFilters): void {

    const { page, size, ...activeFilters } = filters;

    this._filters.set(activeFilters);
    this._currentPage.set(0);

    this.loadAuditLogs();
  }

  /**
   * Clear all filters and reload.
   */
  clearFilters(): void {

    this._filters.set({});
    this._currentPage.set(0);

    this.loadAuditLogs();
  }

  /**
   * Navigate to another page.
   */
  changePage(page: number): void {

    if (page < 0 || page >= this._totalPages()) {
      return;
    }

    this._currentPage.set(page);
    this.loadAuditLogs();
  }

  /**
   * Change page size and return to the first page.
   */
  changePageSize(size: number): void {

    if (size <= 0) {
      return;
    }

    this._pageSize.set(size);
    this._currentPage.set(0);

    this.loadAuditLogs();
  }

  /**
   * Refresh the current audit log results.
   */
  refresh(): void {
    this.loadAuditLogs();
  }
}
