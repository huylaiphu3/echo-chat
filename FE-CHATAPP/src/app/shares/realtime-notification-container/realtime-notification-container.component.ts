import { Component, OnInit, OnDestroy, ViewContainerRef, Injector } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RealtimeNotificationItemComponent, NotificationItem } from '../realtime-notification-item/realtime-notification-item.component';
import { RealtimeNotificationService, NotificationPayload } from '../../core/services/realtime-notification.service';
import { Subject, Subscription, takeUntil } from 'rxjs';

@Component({
  selector: 'app-realtime-notification-container',
  standalone: true,
  imports: [CommonModule, RealtimeNotificationItemComponent],
  templateUrl: './realtime-notification-container.component.html',
  styleUrl: './realtime-notification-container.component.scss'
})
export class RealtimeNotificationContainerComponent implements OnInit, OnDestroy {
  notifications: NotificationItem[] = [];
  private nextId = 0;
  private destroy$ = new Subject<void>();
  private notificationSubscription: Subscription | null = null;

  constructor(
    private realtimeNotificationService: RealtimeNotificationService,
    private injector: Injector
  ) {}

  ngOnInit(): void {
    // Subscribe to the notification queue from service with proper cleanup
    this.notificationSubscription = this.realtimeNotificationService.notifications$
      .pipe(takeUntil(this.destroy$))
      .subscribe((notification: NotificationPayload) => {
        this.addNotification(notification);
      });
  }

  ngOnDestroy(): void {
    if (this.notificationSubscription) {
      this.notificationSubscription.unsubscribe();
    }
    this.destroy$.next();
    this.destroy$.complete();
    this.notifications = [];
  }

  private addNotification(notification: NotificationPayload): void {
    const id = String(this.nextId++);
    // Cast type to ensure it matches the NotificationItem interface (type is already normalized to uppercase)
    const item: NotificationItem = {
      type: notification.type as any,
      title: notification.title,
      message: notification.message,
      id,
      onClose: () => this.removeNotification(id)
    };

    this.notifications.push(item);
  }

  private removeNotification(id: string): void {
    this.notifications = this.notifications.filter((n) => n.id !== id);
  }

  trackByNotificationId(_: number, item: NotificationItem): string {
    return item.id;
  }
}



