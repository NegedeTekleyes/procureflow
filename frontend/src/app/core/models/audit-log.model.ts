
/**
 * Audit entity types supported by the backend.
 * These values must match the Java AuditEntityType enum.
 */
export type AuditEntityType =
  | 'PURCHASE_REQUEST'
  | 'BUDGET'
  | 'USER'
  | 'DEPARTMENT';

/**
 * Actions recorded in the audit log.
 * Keep these values synchronized with the Java AuditAction enum.
 */
export type AuditAction =
  | 'CREATE'
  | 'UPDATE'
  | 'SUBMIT'
  | 'MANAGER_APPROVE'
  | 'FINANCE_APPROVE'
  | 'REJECT'
  | 'CANCEL'
  | 'DEDUCT'
  | 'DISABLE'
  | 'ENABLE'
  | 'RESET_PASSWORD';

/**
 * Represents one audit log record returned by the backend.
 * Matches the AuditLogResponse Java record.
 */
export interface AuditLog {
  id: number;
  entityType: AuditEntityType;
  entityId: number;
  action: AuditAction;
  fromStatus: string | null;
  toStatus: string | null;
  actorId: number;
  actorName: string;
  comment: string | null;
  details: string | null;
  createdAt: string;
}

/**
 * Optional filters supported by GET /api/v1/audit-logs.
 */
export interface AuditLogFilters {
  entityType?: AuditEntityType;
  action?: AuditAction;
  actorId?: number;
  from?: string;
  to?: string;
  page?: number;
  size?: number;
}

/**
 * Paginated response returned by Spring Data.
 * Represents the important fields needed by the UI.
 */
export interface AuditLogPage {
  content: AuditLog[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  numberOfElements: number;
  first: boolean;
  last: boolean;
  empty: boolean;
}
