
import { Component, OnInit, inject } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';

import {
  LucidePlus,
  LucideRefreshCw,
  LucideEye,
  LucideChevronLeft,
  LucideChevronRight,
  LucideAlertCircle,
  LucideFileText
} from '@lucide/angular';

import { PurchaseRequestsStore } from '../../store/purchase-requests.store';

@Component({
  selector: 'app-purchase-requests',
  standalone: true,
  imports: [
    CurrencyPipe,
    DatePipe,
    RouterLink,
    LucidePlus,
    LucideRefreshCw,
    LucideEye,
    LucideChevronLeft,
    LucideChevronRight,
    LucideAlertCircle,
    LucideFileText
  ],
  templateUrl: './purchase-requests.html',
  styleUrl: './purchase-requests.scss'
})
export class PurchaseRequests implements OnInit {
  readonly store = inject(PurchaseRequestsStore);

  ngOnInit(): void {
    this.store.load();
  }
}
