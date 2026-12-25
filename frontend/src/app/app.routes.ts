
import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth-guard';

export const routes: Routes = [

  {
    path: '',
    redirectTo: 'login',
    pathMatch: 'full'
  },

  {
    path: 'login',
    loadComponent: () =>
      import('./features/auth/login')
        .then(m => m.Login)
  },

  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/dashboard/dashboard')
        .then(m => m.Dashboard),

    children: [

      {
        path: 'dashboard',
        loadComponent: () =>
          import('./features/dashboard-home/dashboard-home')
            .then(m => m.DashboardHome)
      },

      {
        path: 'purchase-requests',
        loadComponent: () =>
          import('./features/purchase-requests/purchase-requests')
            .then(m => m.PurchaseRequests)
      },

      {
        path: 'purchase-requests/new',
        loadComponent: () =>
          import('./features/purchase-requests/create-purchase-request/create-purchase-request')
            .then(m => m.CreatePurchaseRequest)
      },

      {
        path: 'purchase-requests/:id',
        loadComponent: () =>
          import('./features/purchase-request-details/purchase-request-details')
            .then(m => m.PurchaseRequestDetails)
      },

      {
        path: 'approvals/manager',
        loadComponent: () =>
          import('./features/approvals/manager-approval-queue/manager-approval-queue')
            .then(m => m.ManagerApprovalQueue)
      },

      {
        path: 'approvals/finance',
        loadComponent: () =>
          import('./features/approvals/finance-approval-queue/finance-approval-queue')
            .then(m => m.FinanceApprovalQueue)
      },

      {
        path: 'team-requests',
        loadComponent: () =>
          import('./features/purchase-requests/team-requests/team-requests')
            .then(m => m.TeamRequests)
      },

      {
        path: 'users',
        loadComponent: () =>
          import('./features/users/user-management/user-management')
            .then(m => m.UserManagement)
      },

      {
        path: 'departments',
        loadComponent: () =>
          import('./features/departments/department-management/department-management')
            .then(m => m.DepartmentManagement)
      },

      // Budget management
      {
        path: 'budgets',
        loadComponent: () =>
          import('./features/budgets/budget-management/budget-management')
            .then(m => m.BudgetManagement)
      },
      {
  path: 'audit-logs',
  loadComponent: () =>
    import('./features/audit-logs/audit-log-management/audit-log-management')
      .then(m => m.AuditLogManagement)
}

    ]
  },

  {
    path: '**',
    loadComponent: () =>
      import('./shared/not-found/not-found')
        .then(m => m.NotFound)
  }

];
