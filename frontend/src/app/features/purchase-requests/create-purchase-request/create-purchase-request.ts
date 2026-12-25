
import { Component, inject, signal } from '@angular/core';
import {
  FormBuilder,
  ReactiveFormsModule,
  Validators
} from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { PurchaseRequestService } from '../../../core/services/purchase-request.service';


@Component({
  selector: 'app-create-purchase-request',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './create-purchase-request.html',
  styleUrl: './create-purchase-request.scss'
})
export class CreatePurchaseRequest {
  private readonly fb = inject(FormBuilder);
  private readonly purchaseRequestService = inject(PurchaseRequestService);
  private readonly router = inject(Router);

  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    title: ['', [
      Validators.required,
      Validators.minLength(5),
      Validators.maxLength(200)
    ]],
    justification: ['', [
      Validators.required,
      Validators.minLength(10),
      Validators.maxLength(2000)
    ]]
  });

  createDraft(): void {
    if (this.form.invalid || this.submitting()) {
      this.form.markAllAsTouched();
      return;
    }

    this.submitting.set(true);
    this.errorMessage.set(null);

    this.purchaseRequestService.createDraft(this.form.getRawValue())
      .subscribe({
        next: (request) => {
          this.submitting.set(false);

          // Open the newly created request.
          this.router.navigate(['/purchase-requests', request.id]);
        },
        error: (error: unknown) => {
          this.submitting.set(false);
          this.errorMessage.set(this.getErrorMessage(error));
        }
      });
  }

  private getErrorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      return error.error?.detail
        ?? error.error?.message
        ?? 'Unable to create the purchase request. Please try again.';
    }

    return 'An unexpected error occurred. Please try again.';
  }
}
