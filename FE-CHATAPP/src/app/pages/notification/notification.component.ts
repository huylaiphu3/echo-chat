import { CommonModule } from '@angular/common';
import {Component, OnInit} from '@angular/core';
import { Router } from '@angular/router';
import { LoginService } from '../../core/services/login.service';
import { SidebarComponent } from '../../layouts/sidebar/sidebar.component';
import { NotificationService } from '../../core/services/notification.service';

type NotificationType = 'NEW_MESSAGE' | 'CONVERSATION' | 'SYSTEM';

interface NotificationItem {
  id: string;
  type: NotificationType;
  title: string;
  content: string;
  createdAt: string;
  isRead: boolean;
}

@Component({
  selector: 'app-notification',
  standalone: true,
  imports: [CommonModule, SidebarComponent],
  providers: [NotificationService],
  templateUrl: './notification.component.html',
  styleUrl: './notification.component.scss'
})
export class NotificationComponent implements OnInit {
  protected sidebarActiveTab = 'notifications';
  protected activeFilter: 'all' | 'unread' = 'all';

  protected notifications: NotificationItem[] = [];

  constructor(
    private readonly router: Router,
    private readonly loginService: LoginService,
    private notificationService: NotificationService
  ) {}

  ngOnInit() {
    this.getNotifications();
  }

  getNotifications = () => {
    this.notificationService.getAllNotifications().subscribe({
      next: (response) => {
        console.log(response);
        this.notifications = response.data;
      },
      error: (error) => {
        console.log(error);
      }
    });
  }

  protected onSidebarTabChange(tab: string): void {
    this.sidebarActiveTab = tab;

    if (tab === 'notifications') {
      return;
    }

    if (tab === 'new-message') {
      this.router.navigate(['/chat']);
      return;
    }

    if (tab === 'profile') {
      this.router.navigate(['/profile']);
      return;
    }
  }

  protected onSidebarProfileClick(): void {
    this.sidebarActiveTab = 'profile';
    this.router.navigate(['/profile']);
  }

  protected onSidebarLogout(): void {
    this.loginService.clear();
    this.router.navigate(['/login']);
  }

  protected setFilter(filter: 'all' | 'unread'): void {
    this.activeFilter = filter;
  }

  protected markAsRead(id: string): void {
    this.notifications = this.notifications.map((item) =>
      item.id === id ? { ...item, isRead: true } : item
    );
  }

  protected markAllAsRead(): void {
    this.notifications = this.notifications.map((item) => ({ ...item, isRead: true }));
  }

  protected get unreadCount(): number {
    return this.notifications.filter((item) => !item.isRead).length;
  }

  protected get filteredNotifications(): NotificationItem[] {
    if (this.activeFilter === 'unread') {
      return this.notifications.filter((item) => !item.isRead);
    }

    return this.notifications;
  }

  protected getTypeLabel(type: NotificationType): string {
    if (type === 'NEW_MESSAGE') {
      return 'Message';
    }

    if (type === 'CONVERSATION') {
      return 'Conversation';
    }

    return 'System';
  }

  protected getTimeAgo(iso: string): string {
    const diffMinutes = Math.max(1, Math.floor((Date.now() - new Date(iso).getTime()) / 60000));

    if (diffMinutes < 60) {
      return `${diffMinutes}m ago`;
    }

    const diffHours = Math.floor(diffMinutes / 60);
    if (diffHours < 24) {
      return `${diffHours}h ago`;
    }

    return `${Math.floor(diffHours / 24)}d ago`;
  }

  protected trackById(_index: number, item: NotificationItem): string {
    return item.id;
  }
}
