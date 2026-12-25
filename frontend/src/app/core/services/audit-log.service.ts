
import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';

import {
  AuditLogFilters,
  AuditLogPage
} from '../models/audit-log.model';

@Service()
export class AuditLogService {

  private readonly http = inject(HttpClient);

  private readonly apiUrl = '/api/v1/audit-logs';

  /**
   * Retrieve audit logs with optional filters and pagination.
   */
  getAuditLogs(
    filters: AuditLogFilters = {}
  ): Observable<AuditLogPage> {

    let params = new HttpParams();

    if (filters.entityType) {
      params = params.set('entityType', filters.entityType);
    }

    if (filters.action) {
      params = params.set('action', filters.action);
    }

    if (filters.actorId !== undefined) {
      params = params.set('actorId', filters.actorId);
    }

    if (filters.from) {
      params = params.set('from', filters.from);
    }

    if (filters.to) {
      params = params.set('to', filters.to);
    }

    params = params
      .set('page', filters.page ?? 0)
      .set('size', filters.size ?? 10);

    return this.http.get<AuditLogPage>(this.apiUrl, { params });
  }
}
