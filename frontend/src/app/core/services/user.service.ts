
import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  CreateUserRequest,
  ResetPasswordRequest,
  UpdateUserRequest,
  User
} from '../models/user.model';

@Injectable({
  providedIn: 'root'
})
export class UserService {

  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/api/v1/users';

  /**
   * Retrieves all users.
   */
  getUsers(): Observable<User[]> {
    return this.http.get<User[]>(this.apiUrl);
  }

  /**
   * Retrieves one user by ID.
   */
  getUserById(id: number): Observable<User> {
    return this.http.get<User>(`${this.apiUrl}/${id}`);
  }

  /**
   * Creates a new user.
   */
  createUser(payload: CreateUserRequest): Observable<User> {
    return this.http.post<User>(this.apiUrl, payload);
  }

  /**
   * Updates a user's full name and department.
   */
  updateUser(
    id: number,
    payload: UpdateUserRequest
  ): Observable<User> {
    return this.http.put<User>(
      `${this.apiUrl}/${id}`,
      payload
    );
  }

  /**
   * Disables a user account.
   */
  disableUser(id: number): Observable<void> {
    return this.http.patch<void>(
      `${this.apiUrl}/${id}/disable`,
      {}
    );
  }

  /**
   * Enables a previously disabled user account.
   */
  enableUser(id: number): Observable<void> {
    return this.http.patch<void>(
      `${this.apiUrl}/${id}/enable`,
      {}
    );
  }

  /**
   * Resets a user's password.
   */
  resetPassword(
    id: number,
    payload: ResetPasswordRequest
  ): Observable<void> {
    return this.http.post<void>(
      `${this.apiUrl}/${id}/reset-password`,
      payload
    );
  }
}
