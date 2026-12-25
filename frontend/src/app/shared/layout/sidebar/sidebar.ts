
import { Component, EventEmitter, inject, Input, Output, computed } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';

import {
  LucideHouse,
  LucideFileText,
  LucideClipboardCheck,
  LucideUsers,
  LucideBuilding2,
  LucideWallet,
  LucideMenu,
  LucidePanelLeftClose,
  LucideClipboardList
} from '@lucide/angular';

import {
  NavigationItem,
  ROLE_NAVIGATION,
  UserRole
} from '../../../core/config/navigation.config';

import { Auth } from '../../../core/services/auth.service';

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [
    RouterLink,
    RouterLinkActive,
    LucideHouse,
    LucideFileText,
    LucideClipboardCheck,
    LucideUsers,
    LucideBuilding2,
    LucideWallet,
    LucideMenu,
    LucidePanelLeftClose,
    LucideClipboardList
  ],
  templateUrl: './sidebar.html',
  styleUrl: './sidebar.scss',
    host: {
    '[class.sidebar-collapsed]': 'collapsed'
    }
})
export class Sidebar {
  private readonly auth = inject(Auth);

  readonly currentUser = this.auth.currentUser;

  @Input() collapsed = false;
  @Output() collapsedChange = new EventEmitter<boolean>();

  readonly visibleNavigation = computed(() => {
    const role = this.currentUser()?.role as UserRole | undefined;

    if (!role || !ROLE_NAVIGATION[role]) {
      return [];
    }

    return ROLE_NAVIGATION[role];
  });

  hasNavigation(item: NavigationItem): boolean {
    return this.visibleNavigation().includes(item);
  }

  toggleSidebar(): void {
    this.collapsedChange.emit(!this.collapsed);
  }
}
