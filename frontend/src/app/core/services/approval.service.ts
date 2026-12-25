
import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable, Service } from '@angular/core';
import { Observable } from 'rxjs';

import {
  PurchaseRequest,
  PurchaseRequestPage,
  RejectPurchaseRequest
} from '../models/purchase-request.model';

/**
 * Handles manager and finance approval operations.
 *
 * Approval operations are kept separate from general
 * purchase request operations for clearer responsibility.
 */
@Service()
export class ApprovalService {
  private readonly http = inject(HttpClient);

  private readonly apiUrl = '/api/v1/approvals';
  private readonly purchaseRequestUrl = '/api/v1/purchase-requests';

  /**
   * Retrieves the approval queue visible to the logged-in manager.
   */
  getManagerApprovalQueue(
    page = 0,
    size = 10
  ): Observable<PurchaseRequestPage> {
    const params = new HttpParams()
      .set('page', page)
      .set('size', size)
      .set('sort', 'submittedAt,asc');

    return this.http.get<PurchaseRequestPage>(
      `${this.apiUrl}/manager/queue`,
      { params }
    );
  }

  /**
   * Approves a submitted purchase request.
   */
  approveRequest(requestId: number): Observable<PurchaseRequest> {
    return this.http.post<PurchaseRequest>(
      `${this.purchaseRequestUrl}/${requestId}/manager-approve`,
      null
    );
  }

  /**
   * Rejects a purchase request with a mandatory comment.
   */
  rejectRequest(
    requestId: number,
    payload: RejectPurchaseRequest
  ): Observable<PurchaseRequest> {
    return this.http.post<PurchaseRequest>(
      `${this.apiUrl}/manager/${requestId}/reject`,
      payload
    );
  }
 
/**
 * Retrieve purchase requests awaiting finance approval.
 */
getFinanceApprovalQueue(
  page = 0,
  size = 10
): Observable<PurchaseRequestPage> {
  const params = new HttpParams()
    .set('page', page)
    .set('size', size)
    .set('sort', 'submittedAt,asc');

  return this.http.get<PurchaseRequestPage>(
    `${this.apiUrl}/finance/queue`,
    { params }
  );
}

/**
 * Approve a purchase request as a finance user.
 */
financeApproveRequest(
  requestId: number
): Observable<PurchaseRequest> {
  return this.http.post<PurchaseRequest>(
    `${this.apiUrl}/finance/${requestId}/approve`,
    null
  );
}

/**
 * Reject a purchase request as a finance user.
 */
financeRejectRequest(
  requestId: number,
  payload: RejectPurchaseRequest
): Observable<PurchaseRequest> {
  return this.http.post<PurchaseRequest>(
    `${this.apiUrl}/finance/${requestId}/reject`,
    payload
  );
}

}
