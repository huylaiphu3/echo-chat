import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { RealtimeNotificationContainerComponent } from './shares/realtime-notification-container/realtime-notification-container.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RealtimeNotificationContainerComponent],
  templateUrl: './app.component.html',
  styleUrl: './app.component.scss'
})
export class AppComponent {}
