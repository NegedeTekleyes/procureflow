
import { CommonModule } from '@angular/common';
import { Component, effect, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  CreateUserRequest,
  UpdateUserRequest,
  User,
  UserRole
} from '../../../core/models/user.model';
import { UsersStore } from '../../../store/users.store';

type UserDialog = 'create' | 'edit' | 'reset' | 'status' | null;

@Component({
  selector: 'app-user-management',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './user-management.html',
  styleUrl: './user-management.scss'
})
export class UserManagement {
  readonly store = inject(UsersStore);

  // Controls which dialog is currently visible.
  readonly activeDialog = signal<UserDialog>(null);
  readonly selectedUser = signal<User | null>(null);

  // Filter values.
  readonly searchTerm = signal('');
  readonly selectedRole = signal<UserRole | ''>('');
  readonly selectedStatus = signal<'ALL' | 'ACTIVE' | 'DISABLED'>('ALL');

  // Create-user form values.
  readonly createFullName = signal('');
  readonly createEmail = signal('');
  readonly createPassword = signal('');
  readonly createRole = signal<UserRole>('EMPLOYEE');
  readonly createDepartmentId = signal<number | null>(null);

  // Edit-user form values.
  readonly editFullName = signal('');
  readonly editDepartmentId = signal<number | null>(null);

  // Reset-password form value.
  readonly newPassword = signal('');

  // Local validation feedback.
  readonly formError = signal<string | null>(null);

  readonly roles: UserRole[] = [
    'EMPLOYEE',
    'MANAGER',
    'FINANCE',
    'ADMIN'
  ];

  constructor() {
    this.store.load();

    // Close the active dialog after a successful operation.
    effect(() => {
      if (this.store.successMessage() && this.activeDialog()) {
        this.closeDialog();
      }
    });
  }

  // Apply filters whenever the user changes a filter field.
  applyFilters(): void {
    this.store.setFilters({
      search: this.searchTerm(),
      role: this.selectedRole(),
      status: this.selectedStatus()
    });
  }

  clearFilters(): void {
    this.searchTerm.set('');
    this.selectedRole.set('');
    this.selectedStatus.set('ALL');
    this.store.clearFilters();
  }

  refresh(): void {
    this.store.load();
  }

  openCreateDialog(): void {
    this.resetFormValues();
    this.store.clearMessages();
    this.activeDialog.set('create');
  }

  openEditDialog(user: User): void {
    this.resetFormValues();
    this.store.clearMessages();

    this.selectedUser.set(user);
    this.editFullName.set(user.fullName);
    this.editDepartmentId.set(user.departmentId);
    this.activeDialog.set('edit');
  }

  openResetPasswordDialog(user: User): void {
    this.resetFormValues();
    this.store.clearMessages();

    this.selectedUser.set(user);
    this.activeDialog.set('reset');
  }

  openStatusDialog(user: User): void {
    this.resetFormValues();
    this.store.clearMessages();

    this.selectedUser.set(user);
    this.activeDialog.set('status');
  }

  closeDialog(): void {
    this.activeDialog.set(null);
    this.selectedUser.set(null);
    this.formError.set(null);
  }

  onCreateRoleChange(role: UserRole): void {
    this.createRole.set(role);

    // Finance and Admin accounts do not belong to a department.
    if (role === 'FINANCE' || role === 'ADMIN') {
      this.createDepartmentId.set(null);
    }
  }

  setCreateDepartment(value: string | number | null): void {
    this.createDepartmentId.set(
      value === null || value === '' ? null : Number(value)
    );
  }

  setEditDepartment(value: string | number | null): void {
    this.editDepartmentId.set(
      value === null || value === '' ? null : Number(value)
    );
  }

  createUser(): void {
    const fullName = this.createFullName().trim();
    const email = this.createEmail().trim();
    const password = this.createPassword();
    const role = this.createRole();
    const departmentId = this.createDepartmentId();

    if (!fullName || !email || !password) {
      this.formError.set('Please complete all required fields.');
      return;
    }

    if (this.requiresDepartment(role) && departmentId === null) {
      this.formError.set('Please select a department for this role.');
      return;
    }

    const payload: CreateUserRequest = {
      fullName,
      email,
      password,
      role,
      departmentId: this.requiresDepartment(role) ? departmentId : null
    };

    this.formError.set(null);
    this.store.createUser(payload);
  }

  updateUser(): void {
    const user = this.selectedUser();
    const fullName = this.editFullName().trim();

    if (!user) {
      this.formError.set('No user has been selected.');
      return;
    }

    if (!fullName) {
      this.formError.set('Full name is required.');
      return;
    }

    if (
      this.requiresDepartment(user.role) &&
      this.editDepartmentId() === null
    ) {
      this.formError.set('Please select a department.');
      return;
    }

    const payload: UpdateUserRequest = {
      fullName,
      departmentId: this.requiresDepartment(user.role)
        ? this.editDepartmentId()
        : null
    };

    this.formError.set(null);
    this.store.updateUser(user.id, payload);
  }

  resetUserPassword(): void {
    const user = this.selectedUser();
    const password = this.newPassword();

    if (!user) {
      this.formError.set('No user has been selected.');
      return;
    }

    if (!password.trim()) {
      this.formError.set('Please enter a new password.');
      return;
    }

    this.formError.set(null);
    this.store.resetPassword(user.id, { newPassword: password });
  }

  confirmStatusChange(): void {
    const user = this.selectedUser();

    if (!user) {
      return;
    }

    this.formError.set(null);

    if (user.enabled) {
      this.store.disableUser(user.id);
    } else {
      this.store.enableUser(user.id);
    }
  }

  requiresDepartment(role: UserRole): boolean {
    return role === 'EMPLOYEE' || role === 'MANAGER';
  }

  departmentName(departmentId: number | null): string {
    if (departmentId === null) {
      return 'Not applicable';
    }

    return this.store.departments().find(
      department => department.id === departmentId
    )?.name ?? 'Unknown department';
  }

  trackUser(_: number, user: User): number {
    return user.id;
  }

  private resetFormValues(): void {
    this.formError.set(null);

    this.createFullName.set('');
    this.createEmail.set('');
    this.createPassword.set('');
    this.createRole.set('EMPLOYEE');
    this.createDepartmentId.set(null);

    this.editFullName.set('');
    this.editDepartmentId.set(null);

    this.newPassword.set('');
  }
}
