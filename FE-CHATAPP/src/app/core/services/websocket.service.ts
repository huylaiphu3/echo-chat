import { Injectable, OnDestroy } from '@angular/core';
import { Client } from '@stomp/stompjs';
import { Subject } from 'rxjs';
import { environment } from '../../../environments/environments';
import { LoginService } from './login.service';

export interface WsEvent {
  type: 'NEW_MESSAGE' | 'MESSAGE_READ' | 'NEW_CONVERSATION' | 'TYPING' | string;
  // NEW_MESSAGE fields
  conversationId?: string;
  messageId?: string;
  senderId?: string;
  senderName?: string;
  senderAvatar?: string;
  content?: string;
  messageType?: string;
  time?: string;
  isTyping?: boolean;
}

@Injectable({ providedIn: 'root' })
export class WebSocketService implements OnDestroy {
  private client: Client | null = null;
  private readonly eventSubject = new Subject<WsEvent>();
  readonly events$ = this.eventSubject.asObservable();

  constructor(private loginService: LoginService) {}

  connect(userId: string): void {
    if (this.client?.active) return;

    const token = this.loginService.getAccessToken();
    const wsUrl = environment.apiUrl
      .replace('https://', 'wss://')
      .replace('http://', 'ws://') + '/ws';

    this.client = new Client({
      brokerURL: wsUrl,
      connectHeaders: { Authorization: `Bearer ${token ?? ''}` },
      reconnectDelay: 5000,
      onConnect: () => {
        this.client!.subscribe(`/user/${userId}/queue/notifications`, (msg) => {
          try {
            this.eventSubject.next(JSON.parse(msg.body) as WsEvent);
          } catch {
            // ignore malformed frames
          }
        });
      },
    });

    this.client.activate();
  }

  disconnect(): void {
    this.client?.deactivate();
    this.client = null;
  }

  ngOnDestroy(): void {
    this.disconnect();
  }
}
