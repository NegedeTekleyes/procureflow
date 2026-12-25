import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  Budget,
  CreateBudgetRequest,
  UpdateBudgetRequest
} from '../models/budget.model';

@Injectable({
  providedIn: 'root'
})
export class BudgetService {
  private readonly http = inject(HttpClient);

  // The Angular proxy forwards /api requests to the Spring Boot backend.
  private readonly apiUrl = '/api/v1/budgets';

  /**
   * Retrieve all department budgets.
   */
  getBudgets(): Observable<Budget[]> {
    return this.http.get<Budget[]>(this.apiUrl);
  }

  /**
   * Retrieve one budget by its database ID.
   */
  getBudgetById(id: number): Observable<Budget> {
    return this.http.get<Budget>(`${this.apiUrl}/${id}`);
  }

  /**
   * Create a budget for a department and fiscal year.
   */
  createBudget(payload: CreateBudgetRequest): Observable<Budget> {
    return this.http.post<Budget>(this.apiUrl, payload);
  }

  /**
   * Update the allocated amount of an existing budget.
   */
  updateBudget(
    id: number,
    payload: UpdateBudgetRequest
  ): Observable<Budget> {
    return this.http.put<Budget>(`${this.apiUrl}/${id}`, payload);
  }
}