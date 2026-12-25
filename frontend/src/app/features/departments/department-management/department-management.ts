
import { Component, effect, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { DepartmentsStore } from '../../../store/departments.store';

@Component({
  selector: 'app-department-management',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './department-management.html',
  styleUrl: './department-management.scss'
})
export class DepartmentManagement {
  readonly store = inject(DepartmentsStore);

  readonly searchTerm = signal('');
  readonly dialogOpen = signal(false);

  readonly departmentCode = signal('');
  readonly departmentName = signal('');
  readonly formError = signal<string | null>(null);

  constructor() {
    this.store.load();

    // Close the create dialog after a successful API response.
    effect(() => {
      if (this.store.successMessage() && this.dialogOpen()) {
        this.closeDialog();
      }
    });
    // Automatically dismiss success notifications after 5 seconds.
effect((onCleanup) => {
  const message = this.store.successMessage();

  if (!message) {
    return;
  }

  const timeoutId = setTimeout(() => {
    this.store.clearSuccessMessage();
  }, 5000);

  // Cancel the previous timer if another notification replaces this one.
  onCleanup(() => clearTimeout(timeoutId));
});
  }

  readonly filteredDepartments = () => {
    const search = this.searchTerm().trim().toLowerCase();

    if (!search) {
      return this.store.departments();
    }

    return this.store.departments().filter(department =>
      department.name.toLowerCase().includes(search) ||
      department.code.toLowerCase().includes(search)
    );
  };

  openDialog(): void {
    this.resetForm();
    this.store.clearMessages();
    this.dialogOpen.set(true);
  }

  closeDialog(): void {
    this.dialogOpen.set(false);
    this.formError.set(null);
  }

  createDepartment(): void {
    const code = this.departmentCode().trim().toUpperCase();
    const name = this.departmentName().trim();

    if (!code || !name) {
      this.formError.set('Department code and name are required.');
      return;
    }

    if (code.length > 25) {
      this.formError.set('Department code cannot exceed 25 characters.');
      return;
    }

    if (name.length > 150) {
      this.formError.set('Department name cannot exceed 150 characters.');
      return;
    }

    this.formError.set(null);

    this.store.createDepartment({ code, name });
  }

  refresh(): void {
    this.store.load();
  }

  trackDepartment(_: number, department: { id: number }): number {
    return department.id;
  }

  private resetForm(): void {
    this.departmentCode.set('');
    this.departmentName.set('');
    this.formError.set(null);
  }
}
