
import { HttpErrorResponse } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { forkJoin, finalize } from 'rxjs';

import { UserService } from '../core/services/user.service';
import { DepartmentService } from '../core/services/department.service';

import {
  CreateUserRequest,
  ResetPasswordRequest,
  UpdateUserRequest,
  User,
  UserFilters
} from '../core/models/user.model';

import { Department } from '../core/models/department.model';

@Injectable({
  providedIn: 'root'
})
export class UsersStore {

  private readonly userService = inject(UserService);
  private readonly departmentService = inject(DepartmentService);

  // Main data
  readonly users = signal<User[]>([]);
  readonly departments = signal<Department[]>([]);

  // Request state
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly error = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  // Tracks which user is currently being processed.
  readonly processingUserId = signal<number | null>(null);

  // Search and filter state
  readonly filters = signal<UserFilters>({
    search: '',
    role: '',
    status: 'ALL'
  });

  /**
   * Returns users matching the selected search and filters.
   */
  readonly filteredUsers = computed(() => {
    const users = this.users();
    const filters = this.filters();

    const search = filters.search.trim().toLowerCase();

    return users.filter(user => {
      const matchesSearch =
        !search ||
        user.fullName.toLowerCase().includes(search) ||
        user.email.toLowerCase().includes(search);

      const matchesRole =
        !filters.role || user.role === filters.role;

      const matchesStatus =
        filters.status === 'ALL' ||
        (filters.status === 'ACTIVE' && user.enabled) ||
        (filters.status === 'DISABLED' && !user.enabled);

      return matchesSearch && matchesRole && matchesStatus;
    });
  });

  readonly totalUsers = computed(() => this.users().length);

  readonly activeUsers = computed(
    () => this.users().filter(user => user.enabled).length
  );

  readonly disabledUsers = computed(
    () => this.users().filter(user => !user.enabled).length
  );

  /**
   * Loads users and departments together.
   */
  load(): void {
    this.loading.set(true);
    this.error.set(null);

    forkJoin({
      users: this.userService.getUsers(),
      departments: this.departmentService.getDepartments()
    })
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: response => {
          this.users.set(response.users);
          this.departments.set(response.departments);
        },
        error: error => {
          this.error.set(this.getErrorMessage(error));
        }
      });
  }

  /**
   * Updates the search and filter criteria.
   */
  setFilters(filters: Partial<UserFilters>): void {
    this.filters.update(current => ({
      ...current,
      ...filters
    }));
  }

  /**
   * Resets all search and filter criteria.
   */
  clearFilters(): void {
    this.filters.set({
      search: '',
      role: '',
      status: 'ALL'
    });
  }

  /**
   * Creates a new user and adds the response to the local list.
   */
  createUser(payload: CreateUserRequest): void {
    this.saving.set(true);
    this.error.set(null);
    this.successMessage.set(null);

    this.userService.createUser(payload)
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: user => {
          this.users.update(users => [user, ...users]);
          this.successMessage.set('User created successfully.');
        },
        error: error => {
          this.error.set(this.getErrorMessage(error));
        }
      });
  }

  /**
   * Updates a user's editable information.
   */
  updateUser(id: number, payload: UpdateUserRequest): void {
    this.processingUserId.set(id);
    this.error.set(null);
    this.successMessage.set(null);

    this.userService.updateUser(id, payload)
      .pipe(finalize(() => this.processingUserId.set(null)))
      .subscribe({
        next: updatedUser => {
          this.users.update(users =>
            users.map(user =>
              user.id === id ? updatedUser : user
            )
          );

          this.successMessage.set('User updated successfully.');
        },
        error: error => {
          this.error.set(this.getErrorMessage(error));
        }
      });
  }

  /**
   * Enables a disabled user account.
   */
  enableUser(id: number): void {
    this.processAccountStatus(id, true);
  }

  /**
   * Disables an active user account.
   */
  disableUser(id: number): void {
    this.processAccountStatus(id, false);
  }

  /**
   * Sends the enable or disable request.
   * The backend returns 204, so update the local state after success.
   */
  private processAccountStatus(id: number, enabled: boolean): void {
    this.processingUserId.set(id);
    this.error.set(null);
    this.successMessage.set(null);

    const request$ = enabled
      ? this.userService.enableUser(id)
      : this.userService.disableUser(id);

    request$
      .pipe(finalize(() => this.processingUserId.set(null)))
      .subscribe({
        next: () => {
          this.users.update(users =>
            users.map(user =>
              user.id === id ? { ...user, enabled } : user
            )
          );

          this.successMessage.set(
            enabled
              ? 'User account enabled successfully.'
              : 'User account disabled successfully.'
          );
        },
        error: error => {
          this.error.set(this.getErrorMessage(error));
        }
      });
  }

  /**
   * Resets a user's password.
   */
  resetPassword(id: number, payload: ResetPasswordRequest): void {
    this.processingUserId.set(id);
    this.error.set(null);
    this.successMessage.set(null);

    this.userService.resetPassword(id, payload)
      .pipe(finalize(() => this.processingUserId.set(null)))
      .subscribe({
        next: () => {
          this.successMessage.set('Password reset successfully.');
        },
        error: error => {
          this.error.set(this.getErrorMessage(error));
        }
      });
  }

  /**
   * Clears feedback messages.
   */
  clearMessages(): void {
    this.error.set(null);
    this.successMessage.set(null);
  }

  /**
   * Extracts a readable message from an API error.
   */
  private getErrorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      return error.error?.detail
        ?? error.error?.message
        ?? 'The operation could not be completed. Please try again.';
    }

    return 'An unexpected error occurred. Please try again.';
  }
}
