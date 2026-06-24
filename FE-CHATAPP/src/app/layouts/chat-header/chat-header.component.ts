import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';

export interface ChatHeaderUser {
  id: string;
  name: string;
  avatar: string;
  status: string;
}

@Component({
  selector: 'app-chat-header',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './chat-header.component.html',
  styleUrl: './chat-header.component.scss'
})
export class ChatHeaderComponent {
  @Input() user: ChatHeaderUser | null = null;
  @Input() showBackButton = false;

  @Output() back = new EventEmitter<void>();
  @Output() search = new EventEmitter<void>();
  @Output() call = new EventEmitter<void>();
  @Output() videoCall = new EventEmitter<void>();
  @Output() info = new EventEmitter<void>();
}

