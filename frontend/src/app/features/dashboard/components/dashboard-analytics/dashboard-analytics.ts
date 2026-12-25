
import {
  Component,
  computed,
  inject
} from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { CurrencyPipe } from '@angular/common';
import { rxResource } from '@angular/core/rxjs-interop';
import { forkJoin, throwError } from 'rxjs';

import { PurchaseRequestService } from '../../../../core/services/purchase-request.service';

@Component({
  selector: 'app-dashboard-analytics',
  imports: [
    CurrencyPipe
  ],
  templateUrl: './dashboard-analytics.html',
  styleUrl: './dashboard-analytics.scss'
})
export class DashboardAnalytics {

  private readonly purchaseRequestService = inject(PurchaseRequestService);

  // Loads the total and status-based request counts.
  private readonly analyticsResource = rxResource({
    params: () => ({
      page: 0,
      size: 1
    }),

    stream: ({ params }) => {
      if (params.page < 0 || params.size <= 0) {
        return throwError(
          () => new Error('Invalid pagination parameters.')
        );
      }

      return forkJoin({
        all: this.purchaseRequestService.getPurchaseRequests(
          params.page,
          params.size
        ),

        draft: this.purchaseRequestService.getPurchaseRequests(
          params.page,
          params.size,
          { status: 'DRAFT' }
        ),

        submitted: this.purchaseRequestService.getPurchaseRequests(
          params.page,
          params.size,
          { status: 'SUBMITTED' }
        ),

        pendingFinance: this.purchaseRequestService.getPurchaseRequests(
          params.page,
          params.size,
          { status: 'PENDING_FINANCE' }
        ),

        ordered: this.purchaseRequestService.getPurchaseRequests(
          params.page,
          params.size,
          { status: 'ORDERED' }
        ),

        rejected: this.purchaseRequestService.getPurchaseRequests(
          params.page,
          params.size,
          { status: 'REJECTED' }
        ),

        cancelled: this.purchaseRequestService.getPurchaseRequests(
          params.page,
          params.size,
          { status: 'CANCELLED' }
        )
      });
    }
  });

  // Expose the dashboard statistics.
  readonly statistics = computed(() => {
    const result = this.analyticsResource.value();

    if (!result) {
      return null;
    }

    return {
      total: result.all.totalElements,
      draft: result.draft.totalElements,
      submitted: result.submitted.totalElements,
      pendingFinance: result.pendingFinance.totalElements,
      ordered: result.ordered.totalElements,
      rejected: result.rejected.totalElements,
      cancelled: result.cancelled.totalElements,

      pendingApproval:
        result.submitted.totalElements +
        result.pendingFinance.totalElements
    };
  });

  readonly loading = this.analyticsResource.isLoading;

  // Prepare the status distribution for the graph.
  readonly statusData = computed(() => {
    const stats = this.statistics();

    if (!stats) {
      return [];
    }

    const rows = [
      {
        label: 'Draft',
        count: stats.draft,
        color: '#94A3B8'
      },
      {
        label: 'Submitted',
        count: stats.submitted,
        color: '#3B82F6'
      },
      {
        label: 'Pending Finance',
        count: stats.pendingFinance,
        color: '#D6A43B'
      },
      {
        label: 'Ordered',
        count: stats.ordered,
        color: '#29945A'
      },
      {
        label: 'Rejected',
        count: stats.rejected,
        color: '#DC6262'
      },
      {
        label: 'Cancelled',
        count: stats.cancelled,
        color: '#64748B'
      }
    ];

    const maximum = Math.max(
      ...rows.map(row => row.count),
      1
    );

    return rows.map(row => ({
      ...row,
      percentage: (row.count / maximum) * 100
    }));
  });

  // Expose user-friendly loading errors.
  readonly error = computed(() => {
    const err = this.analyticsResource.error();

    if (!err) {
      return null;
    }

    if (err instanceof HttpErrorResponse) {
      return err.error?.detail
        ?? err.error?.message
        ?? 'Unable to load dashboard analytics. Please try again.';
    }

    return 'Unable to load dashboard analytics. Please try again.';
  });

  reload(): void {
    this.analyticsResource.reload();
  }
}
