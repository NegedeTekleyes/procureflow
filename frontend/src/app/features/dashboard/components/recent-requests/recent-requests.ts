
import {
  Component,
  computed,
  inject
} from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { rxResource } from '@angular/core/rxjs-interop';
import { throwError } from 'rxjs';

import { PurchaseRequestService } from '../../../../core/services/purchase-request.service';
import { PurchaseRequest } from '../../../../core/models/purchase-request.model';

@Component({
  selector: 'app-recent-requests',
  standalone: true,
  imports: [
    RouterLink,
    CurrencyPipe,
    DatePipe
  ],
  templateUrl: './recent-requests.html',
  styleUrl: './recent-requests.scss'
})
export class RecentRequests {

  private readonly purchaseRequestService = inject(PurchaseRequestService);

  // Loads the five most recent purchase requests.
  private readonly requestsResource = rxResource({
    params: () => ({
      page: 0,
      size: 5
    }),

    stream: ({ params }) => {
      if (params.page < 0 || params.size <= 0) {
        return throwError(
          () => new Error('Invalid pagination parameters.')
        );
      }

      return this.purchaseRequestService.getPurchaseRequests(
        params.page,
        params.size
      );
    }
  });

  // Expose the returned purchase requests.
  readonly requests = computed(
    () => this.requestsResource.value()?.content ?? []
  );

  readonly loading = this.requestsResource.isLoading;

  // Convert technical errors into a user-friendly message.
  readonly error = computed(() => {
    const err = this.requestsResource.error();

    if (!err) {
      return null;
    }

    if (
      err instanceof Error &&
      err.message === 'Invalid pagination parameters.'
    ) {
      return err.message;
    }

    if (err instanceof HttpErrorResponse) {
      return err.error?.detail
        ?? err.error?.message
        ?? 'Unable to load recent purchase requests. Please try again.';
    }

    return 'Unable to load recent purchase requests. Please try again.';
  });

  // Reload requests when the user retries.
  reload(): void {
    this.requestsResource.reload();
  }

  // Convert backend status values into CSS class names.
  getStatusClass(status: string): string {
    return status.toLowerCase().replaceAll('_', '-');
  }
}
