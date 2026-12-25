
export type UserRole =
  | 'EMPLOYEE'
  | 'MANAGER'
  | 'FINANCE'
  | 'ADMIN';

export type NavigationItem =
  | 'dashboard'
  | 'purchaseRequests'
  | 'approvals'
  | 'teamRequests'
  | 'users'
  | 'departments'
  | 'budgets'
  | 'auditLogs';

export const ROLE_NAVIGATION: Record<UserRole, NavigationItem[]> = {
  EMPLOYEE: [
    'dashboard',
    'purchaseRequests'
  ],

  MANAGER: [
    'dashboard',
    'purchaseRequests',
    'approvals',
    'teamRequests'
  ],

  FINANCE: [
    'dashboard',
    'purchaseRequests',
    'approvals',
    'budgets'
  ],

  ADMIN: [
    'dashboard',
    'purchaseRequests',
    'users',
    'departments',
    'budgets',
    'auditLogs'
  ]
};
