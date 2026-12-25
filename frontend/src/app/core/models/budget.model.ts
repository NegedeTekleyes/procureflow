/**
 * Represents a department's allocated budget for a fiscal year.
 * Amounts are returned by the backend as decimal numbers.
 */
export interface Budget {
  id: number;
  departmentId: number;
  departmentName: string;
  fiscalYear: number;
  allocatedAmount: number;
  spentAmount: number;
  remainingAmount: number;
}

/**
 * Payload for creating a new department budget.
 */
export interface CreateBudgetRequest {
  departmentId: number;
  fiscalYear: number;
  allocatedAmount: number;
}

/**
 * Payload for updating an existing budget allocation.
 * Spent amount is intentionally excluded.
 */
export interface UpdateBudgetRequest {
  allocatedAmount: number;
}