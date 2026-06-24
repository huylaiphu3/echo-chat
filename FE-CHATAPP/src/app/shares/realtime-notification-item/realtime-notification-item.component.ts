import { Component, Input, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { trigger, state, style, transition, animate } from '@angular/animations';

export interface NotificationItem {
  id: string;
  type: 'MESSAGE' | 'CONVERSATION' | 'INFO' | 'WARNING' | 'ERROR' | 'SUCCESS' | 'READ';
  title: string;
  message: string;
  onClose?: () => void;
}

@Component({
  selector: 'app-realtime-notification-item',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './realtime-notification-item.component.html',
  styleUrl: './realtime-notification-item.component.scss',
  animations: [
    trigger('slideInOut', [
      transition(':enter', [
        style({ transform: 'translateX(400px)', opacity: 0 }),
        animate('300ms ease-out', style({ transform: 'translateX(0)', opacity: 1 }))
      ]),
      transition(':leave', [
        animate('300ms ease-in', style({ transform: 'translateX(400px)', opacity: 0 }))
      ])
    ])
  ]
})
export class RealtimeNotificationItemComponent implements OnInit, OnDestroy {
  @Input() notification!: NotificationItem;

  private dismissTimeout: any;

  ngOnInit(): void {
    // Auto-dismiss after 4 seconds
    this.dismissTimeout = setTimeout(() => {
      this.close();
    }, 4000);
  }

  ngOnDestroy(): void {
    if (this.dismissTimeout) {
      clearTimeout(this.dismissTimeout);
    }
  }

  close(): void {
    if (this.notification.onClose) {
      this.notification.onClose();
    }
  }

  getIconClass(): string {
    switch (this.notification.type) {
      case 'MESSAGE':
        return 'fas fa-envelope';
      case 'READ':
        return 'fas fa-check-double';
      case 'CONVERSATION':
      case 'SUCCESS':
        return 'fas fa-check-circle';
      case 'WARNING':
        return 'fas fa-exclamation-circle';
      case 'ERROR':
        return 'fas fa-times-circle';
      case 'INFO':
      default:
        return 'fas fa-info-circle';
    }
  }

  getBackgroundClass(): string {
    switch (this.notification.type) {
      case 'MESSAGE':
        return 'bg-info';
      case 'READ':
        return 'bg-read';
      case 'CONVERSATION':
      case 'SUCCESS':
        return 'bg-success';
      case 'WARNING':
        return 'bg-warning';
      case 'ERROR':
        return 'bg-error';
      case 'INFO':
      default:
        return 'bg-info';
    }
  }
}



