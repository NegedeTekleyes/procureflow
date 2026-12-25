
import { Component, inject, ElementRef,
  HostListener, } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';

import {
  AuditAction,
  AuditEntityType,
  AuditLog,
  AuditLogFilters
} from '../../../core/models/audit-log.model';

import { AuditLogsStore } from '../../../store/audit-logs.store';

@Component({
  selector: 'app-audit-log-management',
  imports: [
    DatePipe,
    FormsModule
  ],
  templateUrl: './audit-log-management.html',
  styleUrl: './audit-log-management.scss'
})
export class AuditLogManagement {

  readonly store = inject(AuditLogsStore);
  private readonly elementRef = inject(ElementRef);
private lastFocusedRow: HTMLElement | null = null;
selectedAuditLog: AuditLog | null = null;
dateRangeError = '';
  // Filter form values.
  selectedEntityType: AuditEntityType | '' = '';
  selectedAction: AuditAction | '' = '';
  actorId: number | null = null;
  fromDate = '';
  toDate = '';

  // Entity type filter options.
  readonly entityTypes: {
    value: AuditEntityType;
    label: string;
  }[] = [
    { value: 'PURCHASE_REQUEST', label: 'Purchase Request' },
    { value: 'BUDGET', label: 'Budget' },
    { value: 'USER', label: 'User' },
    { value: 'DEPARTMENT', label: 'Department' }
  ];

  // Audit action filter options.
  readonly actions: {
    value: AuditAction;
    label: string;
  }[] = [
    { value: 'CREATE', label: 'Created' },
    { value: 'UPDATE', label: 'Updated' },
    { value: 'SUBMIT', label: 'Submitted' },
    { value: 'MANAGER_APPROVE', label: 'Manager Approved' },
    { value: 'FINANCE_APPROVE', label: 'Finance Approved' },
    { value: 'REJECT', label: 'Rejected' },
    { value: 'CANCEL', label: 'Cancelled' },
    { value: 'DEDUCT', label: 'Budget Deducted' },
    { value: 'DISABLE', label: 'User Disabled' },
    { value: 'ENABLE', label: 'User Enabled' },
    { value: 'RESET_PASSWORD', label: 'Password Reset' }
  ];

  constructor() {
    this.store.loadAuditLogs();
  }

  /**
   * Apply selected filters.
   */
 applyFilters(): void {

  this.dateRangeError = '';

  // Validate the selected date range.
  if (this.fromDate && this.toDate && this.fromDate > this.toDate) {
    this.dateRangeError = 'The From date cannot be later than the To date.';
    return;
  }

  const filters: AuditLogFilters = {
    ...(this.selectedEntityType && {
      entityType: this.selectedEntityType
    }),

    ...(this.selectedAction && {
      action: this.selectedAction
    }),

    ...(this.actorId !== null && this.actorId > 0 && {
      actorId: this.actorId
    }),

    ...(this.fromDate && {
      from: new Date(this.fromDate).toISOString()
    }),

    ...(this.toDate && {
      to: new Date(this.toDate).toISOString()
    })
  };

  this.store.applyFilters(filters);
}

  /**
   * Clear filters and reload all records.
   */
 clearFilters(): void {

  this.selectedEntityType = '';
  this.selectedAction = '';
  this.actorId = null;
  this.fromDate = '';
  this.toDate = '';
  this.dateRangeError = '';

  this.store.clearFilters();
}
  /**
   * Change the current page.
   */
  changePage(page: number): void {
    this.store.changePage(page);
  }

  /**
   * Change page size.
   */
  changePageSize(size: number): void {
    this.store.changePageSize(size);
  }

  /**
   * Refresh audit logs.
   */
  refresh(): void {
    this.store.refresh();
  }

  /**
   * Convert entity type into a readable label.
   */
  getEntityLabel(entityType: AuditEntityType): string {

    const entity = this.entityTypes.find(
      item => item.value === entityType
    );

    return entity?.label ?? entityType;
  }

  /**
   * Convert action into a readable label.
   */
  getActionLabel(action: AuditAction): string {

    const item = this.actions.find(
      option => option.value === action
    );

    return item?.label ?? action;
  }
  /**
 * Open audit record details.
 */
openDetails(log: AuditLog, event: Event): void {

  this.lastFocusedRow = event.currentTarget as HTMLElement;

  this.selectedAuditLog = log;
}

/**
 * Close dialog and restore focus to the selected row.
 */
closeDetails(): void {

  this.selectedAuditLog = null;

  requestAnimationFrame(() => {
    this.lastFocusedRow?.focus();
    this.lastFocusedRow = null;
  });
}

/**
 * Close dialog when Escape is pressed.
 */
@HostListener('document:keydown.escape')
handleEscapeKey(): void {

  if (this.selectedAuditLog) {
    this.closeDetails();
  }
}

/**
 * Format JSON details for readable display.
 */
formatDetails(details: string | null): string {

  if (!details) {
    return 'No additional details available.';
  }

  try {
    return JSON.stringify(JSON.parse(details), null, 2);
  } catch {
    return details;
  }
}
}
