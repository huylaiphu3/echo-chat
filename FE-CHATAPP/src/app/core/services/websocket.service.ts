import { Injectable, OnDestroy } from '@angular/core';
import { Client } from '@stomp/stompjs';
import { Subject } from 'rxjs';
import { environment } from '../../../environments/environments';
import { LoginService } from './login.service';

export interface WsEvent {
  type: 'NEW_MESSAGE' | 'MESSAGE_READ' | 'NEW_CONVERSATION' | 'TYPING' | 'PRESENCE' | 'CALL_SIGNAL' | string;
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
  // PRESENCE fields
  userId?: string;
  status?: string;
  // CALL_SIGNAL fields (WebRTC)
  signalType?: string;   // OFFER | ANSWER | ICE | END | REJECT
  fromUserId?: string;
  payload?: string;      // SDP or ICE candidate as JSON string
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
        // Canonical user-destination subscription: NO userId in the path.
        // Identity comes from the authenticated STOMP principal; the server sends via
        // convertAndSendToUser(userId, "/queue/notifications", ...). Embedding the id here
        // would break user-destination routing so messages would never arrive.
        this.client!.subscribe(`/user/queue/notifications`, (msg) => {
          try {
            this.eventSubject.next(JSON.parse(msg.body) as WsEvent);
          } catch {
            // ignore malformed frames
          }
        });
        // Realtime presence (online/offline) is broadcast to all clients
        this.client!.subscribe('/topic/presence', (msg) => {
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
