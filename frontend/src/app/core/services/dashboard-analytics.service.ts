import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { PurchaseRequestTrendPoint } from '../models/purchase-request-trend.model';
import { PurchaseRequestSummary } from '../models/purchase-request-summary.model';

@Injectable({
  providedIn: 'root'
})
export class DashboardAnalyticsService {

  private readonly http = inject(HttpClient);

  private readonly apiUrl = '/api/v1/dashboard/analytics';

  /**
   * Retrieves purchase request submission counts grouped by date.
   */
  getPurchaseRequestTrend(
    from: string,
    to: string
  ): Observable<PurchaseRequestTrendPoint[]> {

    const params = new HttpParams()
      .set('from', from)
      .set('to', to);

    return this.http.get<PurchaseRequestTrendPoint[]>(
      `${this.apiUrl}/purchase-request-trend`,
      { params }
    );
  }
  getPurchaseRequestSummary(): Observable<PurchaseRequestSummary> {
  return this.http.get<PurchaseRequestSummary>(
    `${this.apiUrl}/purchase-request-summary`
  );
}
}