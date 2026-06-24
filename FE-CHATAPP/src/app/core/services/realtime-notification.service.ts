import { Injectable } from '@angular/core';
import { Subject, Observable } from 'rxjs';

export type RealtimeToastType = 'MESSAGE' | 'CONVERSATION' | 'GROUP' | 'INFO' | 'WARNING' | 'ERROR' | 'SUCCESS' | 'READ';

export interface NotificationPayload {
  type: RealtimeToastType | string;
  title: string;
  message: string;
}

@Injectable({
  providedIn: 'root'
})
export class RealtimeNotificationService {
  private notificationSubject = new Subject<NotificationPayload>();
  public notifications$: Observable<NotificationPayload> = this.notificationSubject.asObservable();

  constructor() {}

  show(type: RealtimeToastType | string, message: string, title?: string): void {
    console.log('[RealtimeNotificationService] show', type, message, title);
    const normalized = String(type || 'INFO').toUpperCase();

    // Don't show READ notifications (user requested)
    if (normalized === 'READ') {
      return;
    }

    let finalTitle = title || 'Notification';
    let finalMessage = message || 'You have a new notification.';

    // Map types to titles if not provided
    if (!title) {
      switch (normalized) {
        case 'MESSAGE':
          finalTitle = 'New Message';
          if (!message) finalMessage = 'You have a new message.';
          break;
        case 'CONVERSATION':
        case 'GROUP':
          finalTitle = 'Group Update';
          if (!message) finalMessage = 'There is activity in your group.';
          break;
        case 'SUCCESS':
          finalTitle = 'Success';
          if (!message) finalMessage = 'Operation completed successfully.';
          break;
        case 'WARNING':
          finalTitle = 'Warning';
          if (!message) finalMessage = 'Please check this notification.';
          break;
        case 'ERROR':
          finalTitle = 'Error';
          if (!message) finalMessage = 'Something went wrong.';
          break;
        case 'INFO':
        default:
          finalTitle = 'Notification';
          if (!message) finalMessage = 'You have a new notification.';
          break;
      }
    }

    this.notificationSubject.next({
      type: normalized as RealtimeToastType,
      title: finalTitle,
      message: finalMessage
    });
  }
}
