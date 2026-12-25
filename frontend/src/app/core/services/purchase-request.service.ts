
import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  AddLineItemRequest,
  CreatePurchaseRequest,
  EditPurchaseRequest,
  PurchaseRequest,
  PurchaseRequestFilters,
  PurchaseRequestPage
} from '../models/purchase-request.model';

@Injectable({
  providedIn: 'root'
})
export class PurchaseRequestService {

  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/api/v1/purchase-requests';

  /**
   * Retrieves purchase requests with pagination and optional filters.
   *
   * Existing calls such as getPurchaseRequests() and
   * getPurchaseRequests(0, 10) continue to work.
   */
  getPurchaseRequests(
    page: number = 0,
    size: number = 10,
    filters: PurchaseRequestFilters = {}
  ): Observable<PurchaseRequestPage> {

    let params = new HttpParams()
      .set('page', page)
      .set('size', size);

    // Apply status filter only when a status is selected.
    if (filters.status) {
      params = params.set('status', filters.status);
    }

    // Apply search only when the search value is not empty.
    const search = filters.search?.trim();

    if (search) {
      params = params.set('search', search);
    }

    return this.http.get<PurchaseRequestPage>(
      this.apiUrl,
      { params }
    );
  }

  /**
   * Retrieves a single purchase request by its ID.
   */
  getPurchaseRequestById(id: number): Observable<PurchaseRequest> {
    return this.http.get<PurchaseRequest>(
      `${this.apiUrl}/${id}`
    );
  }

  /**
   * Creates a new purchase request in DRAFT status.
   */
  createDraft(
    payload: CreatePurchaseRequest
  ): Observable<PurchaseRequest> {
    return this.http.post<PurchaseRequest>(
      this.apiUrl,
      payload
    );
  }

  /**
   * Adds a line item to an existing draft request.
   */
  addLineItem(
    requestId: number,
    payload: AddLineItemRequest
  ): Observable<PurchaseRequest> {
    return this.http.post<PurchaseRequest>(
      `${this.apiUrl}/${requestId}/items`,
      payload
    );
  }

  /**
   * Submits a draft purchase request for approval.
   */
  submitPurchaseRequest(
    requestId: number
  ): Observable<PurchaseRequest> {
    return this.http.post<PurchaseRequest>(
      `${this.apiUrl}/${requestId}/submit`,
      {}
    );
  }

  /**
   * Updates an existing draft purchase request.
   */
  updateDraft(
    requestId: number,
    payload: EditPurchaseRequest
  ): Observable<PurchaseRequest> {
    return this.http.put<PurchaseRequest>(
      `${this.apiUrl}/${requestId}/draft`,
      payload
    );
  }
}
