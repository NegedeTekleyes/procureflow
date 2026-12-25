
import { HttpErrorResponse } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { finalize } from 'rxjs';

import { DepartmentService } from '../core/services/department.service';
import {
  CreateDepartmentRequest,
  Department
} from '../core/models/department.model';

@Injectable({ providedIn: 'root' })
export class DepartmentsStore {
  private readonly departmentService = inject(DepartmentService);

  readonly departments = signal<Department[]>([]);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly error = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly totalDepartments = computed(() => this.departments().length);

  load(): void {
    this.loading.set(true);
    this.error.set(null);

    this.departmentService.getDepartments()
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: departments => this.departments.set(departments),
        error: error => this.error.set(this.getErrorMessage(error))
      });
  }

  createDepartment(payload: CreateDepartmentRequest): void {
    this.saving.set(true);
    this.error.set(null);
    this.successMessage.set(null);

    this.departmentService.createDepartment(payload)
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: department => {
          this.departments.update(current => [...current, department]);
          this.successMessage.set(
            `Department "${department.name}" was created successfully.`
          );
        },
        error: error => {
          this.error.set(this.getErrorMessage(error));
        }
      });
  }

  clearMessages(): void {
    this.error.set(null);
    this.successMessage.set(null);
  }
  clearSuccessMessage(): void {
  this.successMessage.set(null);
}

  private getErrorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      return error.error?.detail
        ?? error.error?.message
        ?? 'The operation could not be completed. Please try again.';
    }

    return 'An unexpected error occurred. Please try again.';
  }
}
