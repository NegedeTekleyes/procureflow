
import {
  Component,
  computed,
  effect,
  inject,
  signal
} from '@angular/core';
import {
  LucidePlus,
  LucideWallet,
  LucideTrendingUp,
  LucideTrendingDown,
  LucideCircleDollarSign,
  LucideSearch,
  LucideX,
  LucideCheck,
  LucideAlertCircle,
  LucideBuilding2,
  LucideCalendarDays,
  LucidePencil,
  LucideFilter,
  LucideRefreshCw,
  LucideFileText
} from '@lucide/angular';
import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { Budget } from '../../../core/models/budget.model';
import { Department } from '../../../core/models/department.model';

import { DepartmentService } from '../../../core/services/department.service';
import { BudgetsStore } from '../../../store/budgets.store';

@Component({
  selector: 'app-budget-management',
  imports: [
    FormsModule,
    DecimalPipe,

  LucidePlus,
  LucideWallet,
  LucideTrendingUp,
  LucideTrendingDown,
  LucideCircleDollarSign,
  LucideSearch,
  LucideX,
  LucideCheck,
  LucideAlertCircle,
  LucidePencil,
  LucideFileText
  ],
  templateUrl: './budget-management.html',
  styleUrl: './budget-management.scss'
})
export class BudgetManagement {
  readonly store = inject(BudgetsStore);
  private readonly departmentService = inject(DepartmentService);

  // Department data used by the create-budget form.
  readonly departments = signal<Department[]>([]);
  readonly loadingDepartments = signal(false);
  readonly departmentError = signal<string | null>(null);

  // Search and filtering.
  readonly searchTerm = signal('');
  readonly departmentFilter = signal<number | null>(null);
  readonly yearFilter = signal<number | null>(null);

  // Dialog state.
  readonly dialogOpen = signal(false);
  readonly editingBudget = signal<Budget | null>(null);

  // Form fields.
  readonly formDepartmentId = signal<number | null>(null);
  readonly formFiscalYear = signal<number>(new Date().getFullYear());
  readonly formAllocatedAmount = signal<number | null>(null);

  readonly currentYear = new Date().getFullYear();

  // Filter budgets without changing the original store data.
  readonly filteredBudgets = computed(() => {
    const budgets = this.store.budgets();
    const search = this.searchTerm().trim().toLowerCase();
    const departmentId = this.departmentFilter();
    const fiscalYear = this.yearFilter();

    return budgets.filter(budget => {
      const matchesSearch =
        !search ||
        budget.departmentName.toLowerCase().includes(search) ||
        String(budget.fiscalYear).includes(search);

      const matchesDepartment =
        departmentId === null ||
        budget.departmentId === departmentId;

      const matchesYear =
        fiscalYear === null ||
        budget.fiscalYear === fiscalYear;

      return matchesSearch && matchesDepartment && matchesYear;
    });
  });

  readonly isEditMode = computed(
    () => this.editingBudget() !== null
  );

  constructor() {
    this.store.load();
    this.loadDepartments();

    // Close the dialog after a successful create or update.
    effect(() => {
      if (this.store.successMessage()) {
        this.closeDialog();
      }
    });
  }

  /**
   * Load departments for the department selection control.
   */
  private loadDepartments(): void {
    this.loadingDepartments.set(true);
    this.departmentError.set(null);

    this.departmentService.getDepartments().subscribe({
      next: departments => {
        this.departments.set(departments);
        this.loadingDepartments.set(false);
      },
      error: () => {
        this.departmentError.set(
          'Unable to load departments. Please refresh the page.'
        );
        this.loadingDepartments.set(false);
      }
    });
  }

  /**
   * Open an empty form for creating a budget.
   */
  openCreateDialog(): void {
    this.store.clearMessages();

    this.editingBudget.set(null);
    this.formDepartmentId.set(null);
    this.formFiscalYear.set(this.currentYear);
    this.formAllocatedAmount.set(null);

    this.dialogOpen.set(true);
  }

  /**
   * Open the form with an existing budget's allocation.
   */
  openEditDialog(budget: Budget): void {
    this.store.clearMessages();

    this.editingBudget.set(budget);
    this.formDepartmentId.set(budget.departmentId);
    this.formFiscalYear.set(budget.fiscalYear);
    this.formAllocatedAmount.set(budget.allocatedAmount);

    this.dialogOpen.set(true);
  }

  /**
   * Close the create/edit dialog.
   */
  closeDialog(): void {
    this.dialogOpen.set(false);
    this.editingBudget.set(null);
  }

  /**
   * Validate and submit the budget form.
   */
  submitForm(): void {
    const amount = this.formAllocatedAmount();

    if (amount === null || !Number.isFinite(amount) || amount < 0.01) {
      this.store.error.set(
        'Allocated amount must be greater than zero.'
      );
      return;
    }

    if (this.isEditMode()) {
      const budget = this.editingBudget();

      if (!budget) {
        return;
      }

      this.store.updateBudget(budget.id, {
        allocatedAmount: amount
      });

      return;
    }

    const departmentId = this.formDepartmentId();
    const fiscalYear = this.formFiscalYear();

    if (departmentId === null) {
      this.store.error.set('Please select a department.');
      return;
    }

    if (
      !Number.isInteger(fiscalYear) ||
      fiscalYear < 2000 ||
      fiscalYear > 2100
    ) {
      this.store.error.set(
        'Fiscal year must be between 2000 and 2100.'
      );
      return;
    }

    this.store.createBudget({
      departmentId,
      fiscalYear,
      allocatedAmount: amount
    });
  }

  /**
   * Clear all active filters.
   */
  clearFilters(): void {
    this.searchTerm.set('');
    this.departmentFilter.set(null);
    this.yearFilter.set(null);
  }

  /**
   * Track budget rows by their unique database ID.
   */
  trackByBudgetId(_: number, budget: Budget): number {
    return budget.id;
  }
}
