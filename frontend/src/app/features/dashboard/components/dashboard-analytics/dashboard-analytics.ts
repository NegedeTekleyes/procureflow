import { Component, computed, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { rxResource } from '@angular/core/rxjs-interop';
import { BaseChartDirective } from 'ng2-charts';

import {
  ChartData,
  ChartOptions
} from 'chart.js';

import { DashboardAnalyticsService } from '../../../../core/services/dashboard-analytics.service';
import { PurchaseRequestSummary } from '../../../../core/models/purchase-request-summary.model';

type TrendRange = '7' | '30' | '90' | '12m';

@Component({
  selector: 'app-dashboard-analytics',
  standalone: true,
  imports: [BaseChartDirective],
  templateUrl: './dashboard-analytics.html',
  styleUrl: './dashboard-analytics.scss'
})
export class DashboardAnalytics {

  private readonly dashboardAnalyticsService =
    inject(DashboardAnalyticsService);

  // Selected graph date range.
  readonly selectedRange = signal<TrendRange>('30');

  /**
   * Converts a JavaScript Date into yyyy-MM-dd
   * using the browser's local calendar date.
   */
  private formatDate(date: Date): string {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');

    return `${year}-${month}-${day}`;
  }

  /**
   * Calculates the date range used by the graph.
   */
  private readonly dateRange = computed(() => {

    const to = new Date();
    const from = new Date(to);

    switch (this.selectedRange()) {

      case '7':
        from.setDate(from.getDate() - 6);
        break;

      case '30':
        from.setDate(from.getDate() - 29);
        break;

      case '90':
        from.setDate(from.getDate() - 89);
        break;

      case '12m':
        from.setFullYear(from.getFullYear() - 1);
        break;
    }

    return {
      from: this.formatDate(from),
      to: this.formatDate(to)
    };
  });

  /**
   * Retrieves graph data whenever the selected range changes.
   */
  private readonly trendResource = rxResource({
    params: () => this.dateRange(),

    stream: ({ params }) =>
      this.dashboardAnalyticsService.getPurchaseRequestTrend(
        params.from,
        params.to
      )
  });

  readonly loading = this.trendResource.isLoading;

  readonly error = computed(() => {

    const err = this.trendResource.error();

    if (!err) {
      return null;
    }

    if (err instanceof HttpErrorResponse) {
      return err.error?.detail
        ?? err.error?.message
        ?? 'Unable to load purchase request analytics. Please try again.';
    }

    return 'Unable to load purchase request analytics. Please try again.';
  });

  /**
   * Indicates whether the API returned any submissions.
   */
  readonly hasTrendData = computed(() =>
    (this.trendResource.value() ?? [])
      .some(point => point.count > 0)
  );

  /**
   * Builds a continuous daily timeline.
   * Dates missing from the API response receive a count of zero.
   */
  readonly chartData = computed<ChartData<'line'>>(() => {

    const points = this.trendResource.value() ?? [];
    const range = this.dateRange();

    const counts = new Map(
      points.map(point => [point.date, point.count])
    );

    const labels: string[] = [];
    const values: number[] = [];

    const cursor = new Date(`${range.from}T00:00:00`);
    const end = new Date(`${range.to}T00:00:00`);

    while (cursor <= end) {

      const dateKey = this.formatDate(cursor);

      labels.push(
        cursor.toLocaleDateString(undefined, {
          month: 'short',
          day: 'numeric'
        })
      );

      values.push(counts.get(dateKey) ?? 0);

      cursor.setDate(cursor.getDate() + 1);
    }

    return {
      labels,
      datasets: [
        {
          label: 'Submitted Requests',
          data: values,
          borderColor: '#21BAB7',
          backgroundColor: 'rgba(33, 186, 183, 0.12)',
          pointBackgroundColor: '#21BAB7',
          pointBorderColor: '#ffffff',
          pointBorderWidth: 2,
          pointRadius: 3,
          pointHoverRadius: 6,
          borderWidth: 3,
          tension: 0.35,
          fill: true
        }
      ]
    };
  });

  /**
   * Chart configuration.
   */
  readonly chartOptions: ChartOptions<'line'> = {

    responsive: true,
    maintainAspectRatio: false,

    interaction: {
      intersect: false,
      mode: 'index'
    },

    plugins: {
      legend: {
        display: true,
        position: 'top',
        align: 'end'
      },

      tooltip: {
        enabled: true
      }
    },

    scales: {

      x: {
        grid: {
          display: false
        },

        ticks: {
          autoSkip: true,
          maxTicksLimit: 12,
          maxRotation: 0
        },

        title: {
          display: true,
          text: 'Date'
        }
      },

      y: {
        beginAtZero: true,

        ticks: {
          precision: 0,
          stepSize: 1
        },

        title: {
          display: true,
          text: 'Number of Requests'
        }
      }
    }
  };

  /**
   * Changes the date range and reloads the graph.
   */
  changeRange(range: TrendRange): void {
    this.selectedRange.set(range);
  }

  /**
   * Manually retries loading the graph.
   */
  reload(): void {
    this.trendResource.reload();
  }

  // Dashboard summary resource
readonly summaryResource = rxResource({
  params: () => true,
  stream: () => this.dashboardAnalyticsService.getPurchaseRequestSummary()
});

// Summary data
readonly summary = computed<PurchaseRequestSummary | null>(
  () => this.summaryResource.value() ?? null
);

// Summary loading state
readonly summaryLoading = computed(
  () => this.summaryResource.isLoading()
);

// Summary error state
readonly summaryError = computed(() => {
  const error = this.summaryResource.error();

  if (!error) {
    return null;
  }

  if (error instanceof HttpErrorResponse) {
    return error.error?.detail
      ?? error.error?.message
      ?? 'Unable to load dashboard summary.';
  }

  return 'Unable to load dashboard summary.';
});


}