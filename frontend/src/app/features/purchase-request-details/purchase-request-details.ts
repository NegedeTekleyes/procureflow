import {
  Component,
  computed,
  effect,
  inject,
  input,
  signal
} from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { CurrencyPipe, DatePipe } from '@angular/common';
import {
  ReactiveFormsModule,
  FormBuilder,
  FormArray,
  FormControl,
  FormGroup,
  Validators
} from '@angular/forms';
import { RouterLink } from '@angular/router';
import { rxResource } from '@angular/core/rxjs-interop';
import { throwError } from 'rxjs';

import { PurchaseRequestService } from '../../core/services/purchase-request.service';
import {
  AddLineItemRequest,
  EditPurchaseRequest,
  PurchaseRequest
} from '../../core/models/purchase-request.model';
import { Auth } from '../../core/services/auth.service';
import { ApprovalStore } from '../../store/approval.store';

/**
 * Form structure for one line item in the edit form.
 * Each item has its own description, quantity and unit cost.
 */
type EditLineItemForm = FormGroup<{
  description: FormControl<string>;
  quantity: FormControl<number>;
  unitCost: FormControl<number>;
}>;

@Component({
  selector: 'app-purchase-request-details',
  standalone: true,
  imports: [
    RouterLink,
    CurrencyPipe,
    DatePipe,
    ReactiveFormsModule
  ],
  templateUrl: './purchase-request-details.html',
  styleUrl: './purchase-request-details.scss'
})
export class PurchaseRequestDetails {
  private readonly purchaseRequestService = inject(PurchaseRequestService);
  private readonly fb = inject(FormBuilder);


  private readonly auth = inject(Auth)
  // Receives the request ID from the route.
  readonly id = input.required<string>();

  // Validate the route ID before sending it to the backend.
  private readonly validId = computed(() => {
    const parsed = Number(this.id());

    return Number.isSafeInteger(parsed) && parsed > 0
      ? parsed
      : null;
  });

  // Loads the purchase request and tracks loading/error states.
  private readonly requestResource = rxResource({
    params: () => this.validId(),

    stream: ({ params: requestId }) => {
      if (requestId === null) {
        return throwError(
          () => new Error('Invalid purchase request ID.')
        );
      }

      return this.purchaseRequestService.getPurchaseRequestById(requestId);
    }
  });

  // Holds the latest request returned after a successful update.
  private readonly updatedRequest = signal<PurchaseRequest | null>(null);

  // Expose the latest request to the template.
  readonly request = computed(
    () => this.updatedRequest() ?? this.requestResource.value() ?? null
  );

  readonly loading = this.requestResource.isLoading;

  readonly error = computed(() => {
    const err = this.requestResource.error();

    if (!err) {
      return null;
    }

    if (
      err instanceof Error &&
      err.message === 'Invalid purchase request ID.'
    ) {
      return err.message;
    }

    return 'Unable to load this purchase request. Please try again.';
  });

  // --------------------------------------------------
  // ADD LINE ITEM FORM
  // --------------------------------------------------

  readonly lineItemForm = this.fb.nonNullable.group({
    description: [
      '',
      [
        Validators.required,
        Validators.maxLength(300)
      ]
    ],
    quantity: [
      1,
      [
        Validators.required,
        Validators.min(1),
        Validators.max(100000),
        Validators.pattern(/^[0-9]+$/)
      ]
    ],
    unitCost: [
      0,
      [
        Validators.required,
        Validators.min(0),
        Validators.max(9999999.99),
        Validators.pattern(/^\d+(\.\d{1,2})?$/)
      ]
    ]
  });

  readonly addingItem = signal(false);
  readonly addItemError = signal<string | null>(null);

  // --------------------------------------------------
  // EDIT DRAFT FORM
  // --------------------------------------------------

  readonly editingDraft = signal(false);
  readonly savingDraft = signal(false);
  readonly editError = signal<string | null>(null);


  ///

  readonly approvalStore = inject(ApprovalStore)

  readonly currentUser = this.auth.currentUser;

  readonly isManager = computed(() => this.currentUser()?.role == 'MANAGER' )
  /**
   * Creates a typed form group for one editable line item.
   */
  private createEditItemForm(
    item?: AddLineItemRequest
  ): EditLineItemForm {
    return new FormGroup({
      description: new FormControl(item?.description ?? '', {
        nonNullable: true,
        validators: [
          Validators.required,
          Validators.maxLength(300)
        ]
      }),

      quantity: new FormControl(item?.quantity ?? 1, {
        nonNullable: true,
        validators: [
          Validators.required,
          Validators.min(1),
          Validators.max(100000),
          Validators.pattern(/^[0-9]+$/)
        ]
      }),

      unitCost: new FormControl(item?.unitCost ?? 0, {
        nonNullable: true,
        validators: [
          Validators.required,
          Validators.min(0),
          Validators.max(9999999.99),
          Validators.pattern(/^\d+(\.\d{1,2})?$/)
        ]
      })
    });
  }

  readonly editForm = new FormGroup({
    title: new FormControl('', {
      nonNullable: true,
      validators: [
        Validators.required,
        Validators.minLength(5),
        Validators.maxLength(200)
      ]
    }),

    justification: new FormControl('', {
      nonNullable: true,
      validators: [
        Validators.required,
        Validators.minLength(10),
        Validators.maxLength(2000)
      ]
    }),

    items: new FormArray<EditLineItemForm>([])
  });

  // Convenient access to the dynamic line-item controls.
  get editItems(): FormArray<EditLineItemForm> {
    return this.editForm.controls.items;
  }

  /**
   * Loads the existing request data into the edit form.
   * Only DRAFT requests can be edited.
   */
  startEditing(): void {
    const currentRequest = this.request();

    if (
      !currentRequest ||
      currentRequest.status !== 'DRAFT' ||
      this.savingDraft()
    ) {
      return;
    }

    this.editError.set(null);

    this.editForm.controls.title.setValue(currentRequest.title);
    this.editForm.controls.justification.setValue(
      currentRequest.justification
    );

    // Remove any old rows before loading the current items.
    this.editItems.clear();

    currentRequest.items.forEach(item => {
      this.editItems.push(
        this.createEditItemForm({
          description: item.description,
          quantity: item.quantity,
          unitCost: item.unitCost
        })
      );
    });

    this.editForm.markAsPristine();
    this.editForm.markAsUntouched();

    this.editingDraft.set(true);
  }

  /**
   * Adds a new empty line-item row to the edit form.
   */
  addEditItem(): void {
    if (this.editItems.length >= 50) {
      this.editError.set(
        'A purchase request cannot contain more than 50 items.'
      );
      return;
    }

    this.editError.set(null);
    this.editItems.push(this.createEditItemForm());
  }

  /**
   * Removes a line-item row from the edit form.
   */
  removeEditItem(index: number): void {
    if (index < 0 || index >= this.editItems.length) {
      return;
    }

    this.editItems.removeAt(index);
    this.editForm.markAsDirty();
  }

  /**
   * Cancels editing without sending changes to the backend.
   */
  cancelEditing(): void {
    if (this.savingDraft()) {
      return;
    }

    this.editingDraft.set(false);
    this.editError.set(null);
  }

  /**
   * Saves the complete updated draft.
   *
   * The expectedVersion comes from the latest request response.
   * This allows the backend to detect concurrent modifications.
   */
  saveDraft(): void {
    const currentRequest = this.request();

    if (
      !currentRequest ||
      currentRequest.status !== 'DRAFT' ||
      this.savingDraft()
    ) {
      return;
    }

    if (this.editForm.invalid) {
      this.editForm.markAllAsTouched();
      return;
    }

    if (this.editItems.length > 50) {
      this.editError.set(
        'A purchase request cannot contain more than 50 items.'
      );
      return;
    }

    const formValue = this.editForm.getRawValue();

    const payload: EditPurchaseRequest = {
      expectedVersion: currentRequest.version,
      title: formValue.title.trim(),
      justification: formValue.justification.trim(),
      items: formValue.items.map(item => ({
        description: item.description.trim(),
        quantity: item.quantity,
        unitCost: item.unitCost
      }))
    };

    this.savingDraft.set(true);
    this.editError.set(null);

    this.purchaseRequestService
      .updateDraft(currentRequest.id, payload)
      .subscribe({
        next: updatedRequest => {
          this.updatedRequest.set(updatedRequest);
          this.savingDraft.set(false);
          this.editingDraft.set(false);
        },

        error: (error: unknown) => {
          this.savingDraft.set(false);
          this.editError.set(
            this.getErrorMessage(
              error,
              'Unable to update the purchase request. Please try again.'
            )
          );
        }
      });
  }

  // --------------------------------------------------
  // ADD LINE ITEM
  // --------------------------------------------------

  // Calculates a preview from the add-item form values.
  calculateLineTotal(): number {
    const quantity = Number(this.lineItemForm.controls.quantity.value);
    const unitCost = Number(this.lineItemForm.controls.unitCost.value);

    if (!Number.isFinite(quantity) || !Number.isFinite(unitCost)) {
      return 0;
    }

    return quantity * unitCost;
  }

  // Adds one line item to the current draft.
  addLineItem(): void {
    const currentRequest = this.request();

    if (
      !currentRequest ||
      currentRequest.status !== 'DRAFT' ||
      this.addingItem() ||
      this.editingDraft()
    ) {
      return;
    }

    if (currentRequest.items.length >= 50) {
      this.addItemError.set(
        'A purchase request cannot contain more than 50 items.'
      );
      return;
    }

    if (this.lineItemForm.invalid) {
      this.lineItemForm.markAllAsTouched();
      return;
    }

    const payload: AddLineItemRequest = {
      description: this.lineItemForm.controls.description.value.trim(),
      quantity: this.lineItemForm.controls.quantity.value,
      unitCost: this.lineItemForm.controls.unitCost.value
    };

    this.addingItem.set(true);
    this.addItemError.set(null);

    this.purchaseRequestService
      .addLineItem(currentRequest.id, payload)
      .subscribe({
        next: updatedRequest => {
          this.updatedRequest.set(updatedRequest);
          this.addingItem.set(false);

          this.lineItemForm.reset({
            description: '',
            quantity: 1,
            unitCost: 0
          });
        },

        error: (error: unknown) => {
          this.addingItem.set(false);
          this.addItemError.set(
            this.getErrorMessage(
              error,
              'Unable to add the line item. Please try again.'
            )
          );
        }
      });
  }

  // --------------------------------------------------
  // SUBMIT FOR APPROVAL
  // --------------------------------------------------

  readonly submittingRequest = signal(false);
  readonly submitError = signal<string | null>(null);

  /**
   * Submits the current draft purchase request.
   */
  submitRequest(): void {
    const currentRequest = this.request();

    if (
      !currentRequest ||
      currentRequest.status !== 'DRAFT' ||
      this.submittingRequest() ||
      this.editingDraft()
    ) {
      return;
    }

    if (currentRequest.items.length === 0) {
      this.submitError.set(
        'Please add at least one item before submitting this request.'
      );
      return;
    }

    this.submittingRequest.set(true);
    this.submitError.set(null);

    this.purchaseRequestService
      .submitPurchaseRequest(currentRequest.id)
      .subscribe({
        next: updatedRequest => {
          this.updatedRequest.set(updatedRequest);
          this.submittingRequest.set(false);
        },

        error: (error: unknown) => {
          this.submittingRequest.set(false);
          this.submitError.set(
            this.getErrorMessage(
              error,
              'Unable to submit the purchase request. Please try again.'
            )
          );
        }
      });
  }

  // --------------------------------------------------
  // ERROR HANDLING
  // --------------------------------------------------

  private readonly resetStateOnIdChange = effect(() => {
    this.validId();

    this.updatedRequest.set(null);
    this.addItemError.set(null);
    this.submitError.set(null);
    this.editError.set(null);
    this.editingDraft.set(false);
    this.savingDraft.set(false);
    this.addingItem.set(false);
    this.submittingRequest.set(false);
  });

  private getErrorMessage(
    error: unknown,
    fallbackMessage: string
  ): string {
    if (error instanceof HttpErrorResponse) {
      return error.error?.detail
        ?? error.error?.message
        ?? fallbackMessage;
    }

    return 'An unexpected error occurred. Please try again.';
  }
}