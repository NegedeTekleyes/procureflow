
/**
 * Roles supported by ProcureFlow.
 */
export type UserRole =
  | 'EMPLOYEE'
  | 'MANAGER'
  | 'FINANCE'
  | 'ADMIN';

/**
 * User information returned by the backend.
 * Password hashes and passwords are never included.
 */
export interface User {
  id: number;
  fullName: string;
  email: string;
  role: UserRole;
  departmentId: number | null;
  enabled: boolean;
}

/**
 * Payload for creating a new user.
 */
export interface CreateUserRequest {
  fullName: string;
  email: string;
  password: string;
  role: UserRole;
  departmentId: number | null;
}

/**
 * Payload for updating an existing user.
 * Email and role are not editable through this endpoint.
 */
export interface UpdateUserRequest {
  fullName: string;
  departmentId: number | null;
}

/**
 * Payload for resetting a user's password.
 */
export interface ResetPasswordRequest {
  newPassword: string;
}

/**
 * Filters applied to the users displayed in the UI.
 */
export interface UserFilters {
  search: string;
  role: UserRole | '';
  status: 'ALL' | 'ACTIVE' | 'DISABLED';
}
