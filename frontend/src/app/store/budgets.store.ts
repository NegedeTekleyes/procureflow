
import { HttpErrorResponse } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { finalize, Subscription, timer } from 'rxjs';

import {
  Budget,
  CreateBudgetRequest,
  UpdateBudgetRequest
} from '../core/models/budget.model';

import { BudgetService } from '../core/services/budget.service';

@Injectable({
  providedIn: 'root'
})
export class BudgetsStore {
  private readonly budgetService = inject(BudgetService);

  // Main application state.
  readonly budgets = signal<Budget[]>([]);

  // Loading and saving states.
  readonly loading = signal(false);
  readonly saving = signal(false);

  // Feedback messages.
  readonly error = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  // Derived state.
  readonly totalBudgets = computed(() => this.budgets().length);

  readonly totalAllocated = computed(() =>
    this.budgets().reduce(
      (total, budget) => total + budget.allocatedAmount,
      0
    )
  );

  readonly totalSpent = computed(() =>
    this.budgets().reduce(
      (total, budget) => total + budget.spentAmount,
      0
    )
  );

  readonly totalRemaining = computed(() =>
    this.budgets().reduce(
      (total, budget) => total + budget.remainingAmount,
      0
    )
  );

  // Keeps track of the success-message dismissal timer.
  private successMessageTimer?: Subscription;

  /**
   * Load all budgets from the backend.
   */
  load(): void {
    this.loading.set(true);
    this.error.set(null);

    this.budgetService.getBudgets()
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (budgets) => {
          this.budgets.set(budgets);
        },
        error: (error: unknown) => {
          this.error.set(this.getErrorMessage(error));
        }
      });
  }

  /**
   * Create a new department budget.
   */
  createBudget(payload: CreateBudgetRequest): void {
    this.saving.set(true);
    this.clearMessages();

    this.budgetService.createBudget(payload)
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: (createdBudget) => {
          this.budgets.update(current => [
            ...current,
            createdBudget
          ]);

          this.showSuccessMessage(
            'Budget created successfully.'
          );
        },
        error: (error: unknown) => {
          this.error.set(this.getErrorMessage(error));
        }
      });
  }

  /**
   * Update the allocated amount of an existing budget.
   */
  updateBudget(
    id: number,
    payload: UpdateBudgetRequest
  ): void {
    this.saving.set(true);
    this.clearMessages();

    this.budgetService.updateBudget(id, payload)
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: (updatedBudget) => {
          this.budgets.update(current =>
            current.map(budget =>
              budget.id === updatedBudget.id
                ? updatedBudget
                : budget
            )
          );

          this.showSuccessMessage(
            'Budget allocation updated successfully.'
          );
        },
        error: (error: unknown) => {
          this.error.set(this.getErrorMessage(error));
        }
      });
  }

  /**
   * Display a success message and dismiss it after five seconds.
   */
  private showSuccessMessage(message: string): void {
    this.successMessageTimer?.unsubscribe();

    this.successMessage.set(message);

    this.successMessageTimer = timer(5000).subscribe(() => {
      this.successMessage.set(null);
      this.successMessageTimer = undefined;
    });
  }

  /**
   * Clear existing messages and cancel any pending dismissal.
   */
  clearMessages(): void {
    this.error.set(null);
    this.successMessage.set(null);

    this.successMessageTimer?.unsubscribe();
    this.successMessageTimer = undefined;
  }

  /**
   * Extract a useful message from Spring Boot error responses.
   */
  private getErrorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      const response = error.error;

      if (response && typeof response === 'object') {
        const problem = response as {
          detail?: unknown;
          message?: unknown;
          title?: unknown;
        };

        if (typeof problem.detail === 'string') {
          return problem.detail;
        }

        if (typeof problem.message === 'string') {
          return problem.message;
        }

        if (typeof problem.title === 'string') {
          return problem.title;
        }
      }

      if (typeof response === 'string' && response.trim()) {
        return response;
      }
    }

    return 'Something went wrong. Please try again.';
  }
}
