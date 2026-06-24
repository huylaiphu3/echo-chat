import { Component, OnDestroy, OnInit } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Subject, takeUntil } from 'rxjs';
import { LoginService } from './core/services/login.service';
import { NotificationMessage, WebsocketService } from './core/services/websocket.service';
import { RealtimeNotificationContainerComponent } from './shares/realtime-notification-container/realtime-notification-container.component';
import { RealtimeNotificationService } from './core/services/realtime-notification.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RealtimeNotificationContainerComponent],
  templateUrl: './app.component.html',
  styleUrl: './app.component.scss'
})
export class AppComponent implements OnInit, OnDestroy {
  private readonly destroy$ = new Subject<void>();

  constructor(
    private readonly websocketService: WebsocketService,
    private readonly loginService: LoginService,
    private readonly realtimeNotificationService: RealtimeNotificationService
  ) {}

  ngOnInit(): void {
    this.loginService.authState$
      .pipe(takeUntil(this.destroy$))
      .subscribe((isAuthenticated) => {
        if (!isAuthenticated) {
          this.websocketService.disconnect();
          return;
        }

        this.websocketService.connect();
      });

    this.websocketService.message$
      .pipe(takeUntil(this.destroy$))
      .subscribe((message) => this.showRealtimeNotification(message));
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  private showRealtimeNotification(message: NotificationMessage): void {
    this.realtimeNotificationService.show(message.type, message.message, message.title);
  }
}
