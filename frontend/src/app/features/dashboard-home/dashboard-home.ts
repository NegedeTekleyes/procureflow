import { Component } from '@angular/core';
import { LucideBuilding2 } from '@lucide/angular';
import { RecentRequests } from '../dashboard/components/recent-requests/recent-requests';
import { DashboardAnalytics } from '../dashboard/components/dashboard-analytics/dashboard-analytics';

@Component({
  imports: [RecentRequests,DashboardAnalytics],
  selector: 'app-dashboard-home',
  styleUrl: './dashboard-home.scss',
  templateUrl: './dashboard-home.html',
})
export class DashboardHome {}
