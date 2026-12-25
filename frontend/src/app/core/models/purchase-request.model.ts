
/**
 * Represents an individual line item in a purchase request.
 * Matches PurchaseRequestResponse.LineItemResponse in the backend.
 */
export interface PurchaseRequestLineItem {
  id: number;
  description: string;
  quantity: number;
  unitCost: number;
  lineTotal: number;
}

/**
 * Represents a purchase request returned by the backend.
 * Matches the PurchaseRequestResponse Java record.
 */
export interface PurchaseRequest {
  id: number;
  requestNumber: string;
  requesterId: number;
  requesterName: string;
  departmentId: number;
  departmentName: string;
  title: string;
  justification: string;
  status: string;
  totalAmount: number;
  rejectionReason: string | null;
  submittedAt: string | null;
  version: number;
  items: PurchaseRequestLineItem[];
}

/**
 * Payload for creating a new purchase request draft.
 */
export interface CreatePurchaseRequest {
  title: string;
  justification: string;
}

/**
 * Payload for adding a line item to an existing draft.
 */
export interface AddLineItemRequest {
  description: string;
  quantity: number;
  unitCost: number;
}

/**
 * Paginated response returned by the purchase request list endpoint.
 */
export interface PurchaseRequestPage {
  content: PurchaseRequest[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
  first: boolean;
  last: boolean;
}
export interface EditPurchaseRequest {
  expectedVersion: number;
  title: string;
  justification: string;
  items: AddLineItemRequest[];
}

export interface RejectPurchaseRequest {
  comment: string;
}
export interface PurchaseRequestFilters {
  status?: string | null;
  search?: string | null;
}