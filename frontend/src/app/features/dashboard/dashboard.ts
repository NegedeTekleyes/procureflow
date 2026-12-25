
import { Component, inject, signal } from '@angular/core';
import { Router, RouterOutlet } from '@angular/router';

import { LucideLogOut } from '@lucide/angular';

import { Auth } from '../../core/services/auth.service';
import { Sidebar } from '../../shared/layout/sidebar/sidebar';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [
    RouterOutlet,
    LucideLogOut,
    Sidebar
  ],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss'
})
export class Dashboard {
  private readonly auth = inject(Auth);
  private readonly router = inject(Router);

  readonly currentUser = this.auth.currentUser;

  readonly sidebarCollapsed = signal(false);

  logout(): void {
    this.auth.logout().subscribe({
      next: () => this.router.navigate(['/login']),
      error: () => this.router.navigate(['/login'])
    });
  }
}
