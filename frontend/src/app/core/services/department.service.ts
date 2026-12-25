
import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { CreateDepartmentRequest, Department } from '../models/department.model';

@Injectable({
  providedIn: 'root'
})
export class DepartmentService {

  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/api/v1/departments';

  /**
   * Retrieves all departments.
   */
  getDepartments(): Observable<Department[]> {
    return this.http.get<Department[]>(this.apiUrl);
  }

  /**
   * Retrieves one department by its ID.
   */
  getDepartmentById(id: number): Observable<Department> {
    return this.http.get<Department>(`${this.apiUrl}/${id}`);
  }
   createDepartment(payload: CreateDepartmentRequest): Observable<Department> {
    return this.http.post<Department>(this.apiUrl, payload);
  }
}
