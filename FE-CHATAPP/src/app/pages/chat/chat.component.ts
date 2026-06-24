import { CommonModule } from '@angular/common';
import { AfterViewChecked, Component, ElementRef, OnInit, OnDestroy, ViewChild } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { Subject } from 'rxjs';
import { takeUntil } from 'rxjs/operators';
import { ChatHeaderComponent, ChatHeaderUser } from '../../layouts/chat-header/chat-header.component';
import { SidebarComponent } from '../../layouts/sidebar/sidebar.component';
import { ChatService } from '../../core/services/chat.service';
import { UserService } from '../../core/services/user.service';
import { LoginService } from '../../core/services/login.service';
import { WebSocketService, WsEvent } from '../../core/services/websocket.service';
import { CryptoService } from '../../core/services/crypto.service';
import { CallService, CallState } from '../../core/services/call.service';

interface Conversation {
  id: string;
  name: string;
  avatar: string;
  status: string;
  lastMessage: string;
  lastMessageIsOwn: boolean;
  timestamp: string;
  unread: number;
  isGroup: boolean;
  participantId?: string;
}

interface ChatMessage {
  id: string;
  conversationId: string;
  text: string;
  time: string;
  isOwn: boolean;
  seenBy?: SeenReceipt[];
  replyTo?: {
    id: string;
    text: string;
    isOwn: boolean;
    senderName?: string;
    senderId?: string;
  };
  // Thông tin người gửi (dùng cho nhóm chat)
  senderName?: string;
  senderAvatar?: string;
}

interface SeenReceipt {
  userId: string;
  avatar: string;
  name: string;
}

interface GroupMemberOption {
  id: string;
  name: string;
  avatar: string;
}

type GroupRole = 'OWNER' | 'ADMIN' | 'MEMBER';

interface GroupMember {
  id: string;
  name: string;
  avatar: string;
  role: GroupRole;
}

interface GroupSettings {
  conversationId: string;
  members: GroupMember[];
}

@Component({
  selector: 'app-chat',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, SidebarComponent, ChatHeaderComponent],
  providers: [ChatService],
  templateUrl: './chat.component.html',
  styleUrl: './chat.component.scss'
})
export class ChatComponent implements OnInit, OnDestroy, AfterViewChecked {
  @ViewChild('messagesArea') private messagesAreaRef!: ElementRef<HTMLDivElement>;
  @ViewChild('localVideo') private localVideoRef?: ElementRef<HTMLVideoElement>;
  @ViewChild('remoteVideo') private remoteVideoRef?: ElementRef<HTMLVideoElement>;
  private shouldScrollToBottom = false;

  // ─── Video call state (mirrors CallService) ──────────────────────────────────
  protected call: CallState = { status: 'idle', peerUserId: '', peerName: '', conversationId: '', isCaller: false, micOn: true, camOn: true };
  private localStream: MediaStream | null = null;
  private remoteStream: MediaStream | null = null;

  protected activeTab = 'chats';
  protected showMobileChat = false;
  protected showGroupSettingsModal = false;
  protected currentUserId = '';
  protected currentUserName = '';
  protected currentUserAvatar = '';

  // Typing indicator
  protected typingLabel = '';
  private isSendingTyping = false;
  private stopTypingTimer: ReturnType<typeof setTimeout> | null = null;
  private typingDisplayTimer: ReturnType<typeof setTimeout> | null = null;

  // Inline user search panel (legacy flow — handled via the New Chat modal instead)
  protected showUserSearchPanel = false;

  // Presence heartbeat — keep this user marked Online in Redis
  private presenceHeartbeatTimer: ReturnType<typeof setInterval> | null = null;

  protected readonly searchForm;
  protected readonly messageForm;
  protected readonly createGroupForm;
  protected showCreateGroupModal = false;
  protected showNewChatModal = false;
  protected newChatResults: { id: string; username: string; avatarUrl: string }[] = [];
  protected newChatKeyword = '';
  protected selectedAddMemberIds: string[] = [];
  protected userSearchResults: GroupMemberOption[] = [];
  protected isSearchingUsers = false;
  protected selectedGroupAvatarFile: File | null = null;
  protected selectedGroupAvatarPreview: string | null = null;

  private realUserId: string | null = null;

  protected groupMemberOptions: GroupMemberOption[] = [];
  private groupSettingsByConversationId: Record<string, GroupSettings> = {};

  protected conversations: Conversation[] = [];
  protected selectedConversation: Conversation | null = null;
  protected replyingTo: ChatMessage | null = null;
  protected messages: ChatMessage[] = [];

  private readonly destroy$ = new Subject<void>();

  constructor(
    private readonly fb: FormBuilder,
    private readonly chatService: ChatService,
    private readonly userService: UserService,
    private readonly loginService: LoginService,
    private readonly websocketService: WebSocketService,
    private readonly cryptoService: CryptoService,
    private readonly callService: CallService,
    private readonly router: Router,
  ) {
    this.searchForm = this.fb.group({ query: [''] });
    this.messageForm = this.fb.group({
      text: ['', [Validators.required, Validators.maxLength(1000)]]
    });
    this.createGroupForm = this.fb.group({
      name: this.fb.nonNullable.control('', [Validators.required, Validators.minLength(2)]),
      members: this.fb.nonNullable.control<string[]>([], [Validators.required, Validators.minLength(1)])
    });
  }

  ngOnInit(): void {
    this.userService.getMe().pipe(takeUntil(this.destroy$)).subscribe({
      next: (res) => {
        if (res.success) {
          this.currentUserId = String(res.data.id);
          this.currentUserName = res.data.username;
          this.currentUserAvatar = res.data.avatarUrl ?? '';

          // Set up end-to-end encryption identity (generate/load keys, publish public key)
          this.cryptoService.ensureIdentity(this.currentUserId).catch(() => {});

          this.websocketService.connect(this.currentUserId);
          this.websocketService.events$.pipe(takeUntil(this.destroy$)).subscribe(
            (event) => this.handleWsEvent(event)
          );

          // Mirror call state / media streams for the UI
          this.callService.state$.pipe(takeUntil(this.destroy$)).subscribe((s) => (this.call = s));
          this.callService.localStream$.pipe(takeUntil(this.destroy$)).subscribe((s) => (this.localStream = s));
          this.callService.remoteStream$.pipe(takeUntil(this.destroy$)).subscribe((s) => (this.remoteStream = s));

          this.startPresenceHeartbeat();
          this.onGetConversations();
          this.handleGetGroupMemberOptions();
          this.handleGetGroupSettingConversations();
        }
      },
      error: () => this.router.navigate(['/login']),
    });
  }

  ngAfterViewChecked(): void {
    if (this.shouldScrollToBottom) {
      this.scrollToBottom();
      this.shouldScrollToBottom = false;
    }
    // Attach media streams to the <video> elements once they exist in the DOM
    const lv = this.localVideoRef?.nativeElement;
    if (lv && lv.srcObject !== this.localStream) lv.srcObject = this.localStream;
    const rv = this.remoteVideoRef?.nativeElement;
    if (rv && rv.srcObject !== this.remoteStream) rv.srcObject = this.remoteStream;
  }

  ngOnDestroy(): void {
    if (this.call.status !== 'idle') this.callService.hangup();
    this.destroy$.next();
    this.destroy$.complete();
    this.websocketService.disconnect();
    if (this.stopTypingTimer) clearTimeout(this.stopTypingTimer);
    if (this.typingDisplayTimer) clearTimeout(this.typingDisplayTimer);
    if (this.presenceHeartbeatTimer) clearInterval(this.presenceHeartbeatTimer);
  }

  private startPresenceHeartbeat(): void {
    if (this.presenceHeartbeatTimer) return;
    // Keep our own lastSeen fresh in Redis (Online threshold is 5 min on the BE)
    this.chatService.pingPresence().pipe(takeUntil(this.destroy$)).subscribe({ error: () => {} });
    this.presenceHeartbeatTimer = setInterval(() => {
      this.chatService.pingPresence().pipe(takeUntil(this.destroy$)).subscribe({ error: () => {} });
    }, 60_000);
  }

  // ─── WebSocket event handling ────────────────────────────────────────────────

  private handleWsEvent(event: WsEvent): void {
    switch (event.type) {
      case 'NEW_MESSAGE':
        this.handleNewMessage(event);
        break;
      case 'MESSAGE_READ':
        // Need HTTP to refresh seenBy receipts from DB
        if (this.selectedConversation && event.conversationId === this.selectedConversation.id) {
          this.loadMessages(this.selectedConversation.id);
        }
        break;
      case 'NEW_CONVERSATION':
        this.onGetConversations();
        this.handleGetGroupSettingConversations();
        break;
      case 'TYPING':
        this.handleTypingEvent(event);
        break;
      case 'PRESENCE':
        this.handlePresenceEvent(event);
        break;
      case 'CALL_SIGNAL':
        this.handleCallSignal(event);
        break;
    }
  }

  private handleCallSignal(event: WsEvent): void {
    const signalType = event.signalType ?? '';
    const fromUserId = event.fromUserId ?? '';
    const conversationId = event.conversationId ?? '';
    const payload = event.payload ?? '';
    // Resolve caller's display name from the conversation list for the incoming-call UI
    if (signalType === 'OFFER') {
      const conv = this.conversations.find((c) => c.id === conversationId)
        ?? this.conversations.find((c) => c.participantId === fromUserId);
      if (conv) this.callService.setPeerName(conv.name);
    }
    this.callService.handleSignal(signalType, fromUserId, conversationId, payload).catch(() => {});
  }

  // ─── Video call actions ───────────────────────────────────────────────────────
  protected startVideoCall(): void {
    const conv = this.selectedConversation;
    if (!conv || this.call.status !== 'idle') return;
    if (conv.isGroup || !conv.participantId) {
      alert('Gọi video chỉ hỗ trợ hội thoại 1-1.');
      return;
    }
    this.callService.startCall(conv.participantId, conv.id, conv.name).catch((err) => this.reportCallError(err));
  }
  protected acceptCall(): void { this.callService.accept().catch((err) => this.reportCallError(err)); }
  private reportCallError(err: any): void {
    console.error('Call error', err);
    const name = err?.name ? `[${err.name}] ` : '';
    alert('Không thể bắt đầu cuộc gọi: ' + name + (err?.message ?? err));
  }
  protected rejectCall(): void { this.callService.reject(); }
  protected hangupCall(): void { this.callService.hangup(); }
  protected toggleMic(): void { this.callService.toggleMic(); }
  protected toggleCam(): void { this.callService.toggleCam(); }

  private handlePresenceEvent(event: WsEvent): void {
    if (!event.userId || !event.status) return;
    // Update online status on every DIRECT conversation with this user
    let changed = false;
    this.conversations.forEach((c) => {
      if (!c.isGroup && c.participantId === event.userId && c.status !== event.status) {
        c.status = event.status!;
        changed = true;
      }
    });
    // Re-create the array so OnPush/CD reliably re-renders the status dot
    if (changed) this.conversations = [...this.conversations];
  }

  private handleTypingEvent(event: WsEvent): void {
    if (event.conversationId !== this.selectedConversation?.id) return;
    if (this.typingDisplayTimer) { clearTimeout(this.typingDisplayTimer); this.typingDisplayTimer = null; }
    if (event.isTyping) {
      const name = this.selectedConversation?.isGroup
        ? (event.senderName ?? 'Someone')
        : (this.selectedConversation?.name ?? 'User');
      this.typingLabel = `${name} đang gõ...`;
      this.typingDisplayTimer = setTimeout(() => {
        this.typingLabel = '';
        this.typingDisplayTimer = null;
      }, 3000);
    } else {
      this.typingLabel = '';
    }
  }

  private handleNewMessage(event: WsEvent): void {
    if (!event.conversationId || !event.senderId) return;

    const isOwn = event.senderId === this.currentUserId;
    const conversation = this.conversations.find((c) => c.id === event.conversationId);

    // Determine sender display info
    let senderName = event.senderName ?? '';
    let senderAvatar = event.senderAvatar ?? '';
    if (isOwn) {
      senderName = this.currentUserName;
      senderAvatar = this.currentUserAvatar;
    } else if (!senderName && conversation) {
      // DIRECT chat: use conversation name/avatar (which IS the other user)
      senderName = conversation.name;
      senderAvatar = conversation.avatar;
    }

    const newMessage: ChatMessage = {
      id: event.messageId ?? this.createClientId(),
      conversationId: event.conversationId,
      text: event.content ?? '',
      time: event.time ?? new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
      isOwn,
      seenBy: [],
    };
    // Decrypt end-to-end encrypted content for DIRECT conversations
    if (conversation && !conversation.isGroup) {
      this.decryptMessage(newMessage, conversation.participantId);
    }

    // Append to active messages if this conversation is currently open
    if (this.selectedConversation?.id === event.conversationId) {
      const alreadyPresent = this.messages.some((m) => m.id === newMessage.id);
      if (!alreadyPresent) {
        this.messages = [...this.messages, newMessage];
        this.shouldScrollToBottom = true;
      }
      // Mark as read immediately since the user is looking at it
      if (!isOwn) {
        this.chatService.readAllMessages(event.conversationId)
          .pipe(takeUntil(this.destroy$))
          .subscribe({ error: () => {} });
      }
    }

    // Update conversation list preview and unread badge
    if (conversation) {
      conversation.lastMessage = event.content ?? '';
      this.decryptPreview(conversation);
      conversation.lastMessageIsOwn = isOwn;
      conversation.timestamp = event.time ?? 'Now';
      if (!isOwn && this.selectedConversation?.id !== event.conversationId) {
        conversation.unread = (Number(conversation.unread) || 0) + 1;
      }
      // Bubble conversation to the top
      this.conversations = [
        conversation,
        ...this.conversations.filter((c) => c.id !== event.conversationId),
      ];
    } else {
      // Unknown conversation — reload the list to pick it up
      this.onGetConversations();
    }
  }

  // ─── Data loading ────────────────────────────────────────────────────────────

  private loadMessages(conversationId: string): void {
    this.chatService.getMessages(conversationId).pipe(takeUntil(this.destroy$)).subscribe({
      next: (response: any) => {
        // chat-service double-wraps message-service response
        const rawList: any[] = response?.data?.data ?? response?.data ?? [];
        this.messages = rawList.map((m: any) => ({
          id: String(m.id),
          conversationId: String(m.conversationId),
          text: m.text ?? '',
          time: m.time ?? '',
          isOwn: m.isOwn ?? false,
          seenBy: (m.seenBy ?? []).map((s: any) => ({
            userId: String(s.userId),
            name: s.name ?? '',
            avatar: s.avatar ?? '',
          })),
          replyTo: m.replyTo
            ? { id: String(m.replyTo.id), text: m.replyTo.text ?? '', isOwn: m.replyTo.isOwn ?? false }
            : undefined,
        }));
        // Decrypt end-to-end encrypted history for DIRECT conversations
        if (this.selectedConversation && !this.selectedConversation.isGroup) {
          const pid = this.selectedConversation.participantId;
          this.messages.forEach((m) => this.decryptMessage(m, pid));
        }
        this.shouldScrollToBottom = true;
      },
      error: (err) => console.error('Failed to load messages', err),
    });
  }

  handleGetGroupMemberOptions = () => {
    this.chatService.getGroupMemberOption().pipe(takeUntil(this.destroy$)).subscribe({
      next: (result) => {
        if (result.success) {
          this.groupMemberOptions = (result.data ?? []).map((m: any) => ({
            id: String(m.id),
            name: m.name ?? '',
            avatar: m.avatar ?? '',
          }));
        }
      },
      error: (err) => console.error('Failed to load member options', err),
    });
  };

  handleGetGroupSettingConversations = () => {
    this.chatService.getGroupSettingConversations().pipe(takeUntil(this.destroy$)).subscribe({
      next: (response: any) => {
        const list: any[] = response?.data ?? [];
        this.groupSettingsByConversationId = list.reduce((acc: Record<string, GroupSettings>, item: any) => {
          acc[String(item.conversationId)] = {
            conversationId: String(item.conversationId),
            members: (item.members ?? []).map((m: any) => ({
              id: String(m.id),
              name: m.name ?? '',
              avatar: m.avatar ?? '',
              role: (m.role ?? 'MEMBER') as GroupRole,
            })),
          };
          return acc;
        }, {});
      },
      error: (err) => console.error('Failed to load group settings', err),
    });
  };

  onGetConversations = () => {
    this.chatService.getConversations().pipe(takeUntil(this.destroy$)).subscribe({
      next: (response) => {
        if (response.success === true) {
          this.conversations = (response.data ?? []).map((c: any) => ({
            id: String(c.id),
            name: c.name ?? '',
            avatar: c.avatar ?? '',
            status: c.status ?? '',
            lastMessage: c.lastMessage ?? '',
            lastMessageIsOwn: c.lastMessageIsOwn ?? false,
            timestamp: c.timestamp ?? '',
            unread: Number(c.unread ?? 0),
            isGroup: c.isGroup ?? false,
            participantId: c.participantId != null ? String(c.participantId) : undefined,
          }));
          // Decrypt the preview of encrypted DIRECT conversations (we hold the key)
          this.conversations.forEach((conv) => this.decryptPreview(conv));
          if (!this.selectedConversation && this.conversations.length > 0) {
            this.selectConversation(this.conversations[0]);
          }
        }
      },
      error: (err) => console.error('Failed to load conversations', err),
    });
  };

  // ─── Computed getters ────────────────────────────────────────────────────────

  protected get filteredConversations(): Conversation[] {
    const query = (this.searchForm.value.query ?? '').trim().toLowerCase();
    if (!query) return this.conversations;
    return this.conversations.filter((c) => c.name.toLowerCase().includes(query));
  }

  protected get activeMessages(): ChatMessage[] {
    if (!this.selectedConversation) return [];
    return this.messages.filter((m) => m.conversationId === this.selectedConversation!.id);
  }

  protected get headerUser(): ChatHeaderUser | null {
    if (!this.selectedConversation) return null;
    return {
      id: this.selectedConversation.id,
      name: this.selectedConversation.name,
      avatar: this.selectedConversation.avatar,
      status: this.selectedConversation.status,
    };
  }

  protected get selectedGroupSettings(): GroupSettings | null {
    if (!this.selectedConversation?.isGroup) return null;
    return this.groupSettingsByConversationId[this.selectedConversation.id] ?? null;
  }

  protected get availableMembersForSelectedGroup(): GroupMemberOption[] {
    const settings = this.selectedGroupSettings;
    if (!settings) return [];
    const existing = new Set(settings.members.map((m) => m.id));
    return this.groupMemberOptions.filter((m) => !existing.has(m.id));
  }

  protected get canCurrentUserManageMembers(): boolean {
    const settings = this.selectedGroupSettings;
    return settings ? this.getCurrentUserRole(settings) !== null : false;
  }

  protected get canCurrentUserManageRoles(): boolean {
    const settings = this.selectedGroupSettings;
    return settings ? this.getCurrentUserRole(settings) === 'OWNER' : false;
  }

  // ─── Conversation actions ─────────────────────────────────────────────────────

  protected selectConversation(conversation: Conversation): void {
    this.selectedConversation = conversation;
    this.showMobileChat = true;
    this.replyingTo = null;
    this.showGroupSettingsModal = false;
    this.selectedAddMemberIds = [];
    conversation.unread = 0;
    this.typingLabel = '';
    this.messages = [];

    this.loadMessages(conversation.id);
    this.chatService.readAllMessages(conversation.id)
      .pipe(takeUntil(this.destroy$))
      .subscribe({ error: () => {} });
  }

  protected startReply(message: ChatMessage): void { this.replyingTo = message; }
  protected cancelReply(): void { this.replyingTo = null; }
  protected backToConversations(): void { this.showMobileChat = false; }

  protected getMessageSenderLabel(message: ChatMessage | null): string {
    if (!message) {
      return 'user';
    }

    if (message.isOwn) {
      return 'yourself';
    }

    return message.senderName?.trim() || 'user';
  }

  protected getReplySenderLabel(replyTo?: ChatMessage['replyTo']): string {
    if (!replyTo) {
      return 'User';
    }

    if (replyTo.isOwn) {
      return 'You';
    }

    return replyTo.senderName?.trim() || 'User';
  }

  protected onSidebarTabChange(tab: string): void {
    this.activeTab = tab;
    const selected = this.selectedConversation;
    if (!selected) {
      if (this.filteredConversations.length > 0) this.selectConversation(this.filteredConversations[0]);
      return;
    }
    if (!this.filteredConversations.some((c) => c.id === selected.id) && this.filteredConversations.length > 0) {
      this.selectConversation(this.filteredConversations[0]);
    }
  }

  protected onSidebarProfileClick(): void {
    this.activeTab = 'profile';
  }

  protected onSidebarLogout(): void {
    this.websocketService.disconnect();
    this.loginService.clear();
    this.router.navigate(['/login']);
  }

  protected openDirectConversation(user: GroupMemberOption): void {
    this.startDirectChat(user.id);
  }

  // ─── New direct chat modal ────────────────────────────────────────────────────

  protected openNewChatModal(): void {
    this.showNewChatModal = true;
    this.newChatResults = [];
    this.newChatKeyword = '';
  }

  protected closeNewChatModal(): void { this.showNewChatModal = false; }

  protected onNewChatSearch(keyword: string): void {
    this.newChatKeyword = keyword;
    if (!keyword.trim()) { this.newChatResults = []; return; }
    this.chatService.searchUsers(keyword).pipe(takeUntil(this.destroy$)).subscribe({
      next: (res: any) => {
        const users: any[] = res?.data ?? [];
        this.newChatResults = users.filter((u: any) => u.id !== this.currentUserId);
      },
    });
  }

  protected startDirectChat(targetUserId: string): void {
    this.chatService.createDirectConversation(targetUserId).pipe(takeUntil(this.destroy$)).subscribe({
      next: () => {
        this.closeNewChatModal();
        this.onGetConversations();
      },
    });
  }

  // ─── Group modal ──────────────────────────────────────────────────────────────

  protected openCreateGroupModal(): void { this.showCreateGroupModal = true; }
  protected closeCreateGroupModal(): void {
    this.showCreateGroupModal = false;
    this.createGroupForm.reset({ name: '', members: [] });
  }
  protected openGroupSettingsModal(): void {
    if (!this.selectedConversation?.isGroup) return;
    this.showGroupSettingsModal = true;
    this.selectedAddMemberIds = [];
  }
  protected closeGroupSettingsModal(): void {
    this.showGroupSettingsModal = false;
    this.selectedAddMemberIds = [];
  }

  protected onGroupAvatarSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;
    this.selectedGroupAvatarFile = file;
    if (!file) { this.selectedGroupAvatarPreview = null; return; }
    const reader = new FileReader();
    reader.onload = () => { this.selectedGroupAvatarPreview = reader.result as string; };
    reader.readAsDataURL(file);
  }

  // No BE endpoint for deleting a group yet — close the modal for now
  protected deleteCurrentGroup(): void {
    this.closeGroupSettingsModal();
  }

  protected toggleGroupMember(memberId: string): void {
    const members = [...this.createGroupForm.controls.members.value];
    const idx = members.indexOf(memberId);
    if (idx >= 0) members.splice(idx, 1); else members.push(memberId);
    this.createGroupForm.patchValue({ members });
    this.createGroupForm.controls.members.markAsTouched();
  }

  protected isMemberSelected(memberId: string): boolean {
    return this.createGroupForm.controls.members.value.includes(memberId);
  }

  protected createGroup(): void {
    if (this.createGroupForm.invalid) {
      this.createGroupForm.markAllAsTouched();
      return;
    }
    const groupName = this.createGroupForm.controls.name.value.trim();
    const selectedMembers = this.createGroupForm.controls.members.value;

    this.chatService.createGroup(groupName, selectedMembers).pipe(takeUntil(this.destroy$)).subscribe({
      next: () => {
        this.closeCreateGroupModal();
        this.activeTab = 'chats';
        this.onGetConversations();
        this.handleGetGroupSettingConversations();
      },
      error: (err) => console.error('Failed to create group', err),
    });
  }

  protected toggleAddMember(memberId: string): void {
    if (!this.canCurrentUserManageMembers) return;
    if (this.selectedAddMemberIds.includes(memberId)) {
      this.selectedAddMemberIds = this.selectedAddMemberIds.filter((id) => id !== memberId);
    } else {
      this.selectedAddMemberIds = [...this.selectedAddMemberIds, memberId];
    }
  }

  protected isAddMemberSelected(memberId: string): boolean {
    return this.selectedAddMemberIds.includes(memberId);
  }

  protected addSelectedMembersToGroup(): void {
    const settings = this.selectedGroupSettings;
    if (!settings || !this.canCurrentUserManageMembers || !this.selectedAddMemberIds.length) return;

    this.chatService.addMembersToGroup(settings.conversationId, this.selectedAddMemberIds)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => { this.selectedAddMemberIds = []; this.handleGetGroupSettingConversations(); },
        error: (err) => console.error('Failed to add members', err),
      });
  }

  protected removeGroupMember(memberId: string): void {
    const settings = this.selectedGroupSettings;
    if (!settings) return;
    const target = settings.members.find((m) => m.id === memberId);
    if (!target || !this.canRemoveGroupMember(target)) return;

    this.chatService.removeMemberFromGroup(settings.conversationId, [memberId])
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => this.handleGetGroupSettingConversations(),
        error: (err) => console.error('Failed to remove member', err),
      });
  }

  // No BE endpoint for promote/demote yet — local only
  protected promoteGroupMember(memberId: string): void {
    const settings = this.selectedGroupSettings;
    if (!settings) return;
    const target = settings.members.find((m) => m.id === memberId);
    if (target && this.canPromoteGroupMember(target)) target.role = 'ADMIN';
  }

  protected demoteGroupAdmin(memberId: string): void {
    const settings = this.selectedGroupSettings;
    if (!settings) return;
    const target = settings.members.find((m) => m.id === memberId);
    if (target && this.canDemoteGroupMember(target)) target.role = 'MEMBER';
  }

  // ─── Messaging ────────────────────────────────────────────────────────────────

  protected sendMessage(): void {
    if (!this.selectedConversation || this.messageForm.invalid) {
      this.messageForm.markAllAsTouched();
      return;
    }
    const text = (this.messageForm.value.text ?? '').trim();
    if (!text) return;

    const conversation = this.selectedConversation;
    const conversationId = conversation.id;
    const replyToId = this.replyingTo?.id;
    const replyTo = this.replyingTo
      ? { id: this.replyingTo.id, text: this.replyingTo.text, isOwn: this.replyingTo.isOwn }
      : undefined;

    // For DIRECT conversations, encrypt end-to-end before sending; group stays plaintext.
    this.encryptOutgoing(conversation, text).then((wire) =>
      this.sendEncrypted(conversationId, text, wire, replyToId, replyTo));
  }

  private async encryptOutgoing(conversation: Conversation, text: string): Promise<string> {
    if (!conversation.isGroup && conversation.participantId) {
      const wire = await this.cryptoService.encryptFor(conversation.participantId, text);
      if (wire) return wire;
    }
    return text;
  }

  private sendEncrypted(
    conversationId: string, plaintext: string, wire: string,
    replyToId: string | undefined, replyTo: ChatMessage['replyTo'],
  ): void {
    this.chatService.sendMessage(conversationId, wire, 'TEXT', replyToId)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (res: any) => {
          const text = plaintext;
          // Add message immediately using messageQueueId so WS echo deduplicates by same ID
          const msgId: string = res?.data?.messageQueueId ?? this.createClientId();
          const time = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
          if (this.selectedConversation?.id === conversationId) {
            if (!this.messages.some((m) => m.id === msgId)) {
              this.messages = [...this.messages, { id: msgId, conversationId, text, time, isOwn: true, seenBy: [], replyTo }];
              this.shouldScrollToBottom = true;
            }
          }
          this.messageForm.reset({ text: '' });
          this.replyingTo = null;
          // Update conversation list preview immediately
          const conv = this.conversations.find((c) => c.id === conversationId);
          if (conv) {
            conv.lastMessage = text;
            conv.lastMessageIsOwn = true;
            conv.timestamp = time;
            this.conversations = [conv, ...this.conversations.filter((c) => c.id !== conversationId)];
          }
          // Stop typing indicator on send
          if (this.stopTypingTimer) { clearTimeout(this.stopTypingTimer); this.stopTypingTimer = null; }
          if (this.isSendingTyping) {
            this.isSendingTyping = false;
            this.chatService.sendTypingStatus(conversationId, false).pipe(takeUntil(this.destroy$)).subscribe({ error: () => {} });
          }
        },
        error: (err) => console.error('Failed to send message', err),
      });
  }

  protected onMessageInput(): void {
    const conversationId = this.selectedConversation?.id;
    if (!conversationId) return;
    if (!this.isSendingTyping) {
      this.isSendingTyping = true;
      this.chatService.sendTypingStatus(conversationId, true).pipe(takeUntil(this.destroy$)).subscribe({ error: () => {} });
    }
    if (this.stopTypingTimer) clearTimeout(this.stopTypingTimer);
    this.stopTypingTimer = setTimeout(() => {
      this.isSendingTyping = false;
      this.stopTypingTimer = null;
      this.chatService.sendTypingStatus(conversationId, false).pipe(takeUntil(this.destroy$)).subscribe({ error: () => {} });
    }, 2000);
  }

  private scrollToBottom(): void {
    try {
      const el = this.messagesAreaRef?.nativeElement;
      if (el) el.scrollTop = el.scrollHeight;
    } catch { /* ignore */ }
  }

  // ─── Seen receipt display ─────────────────────────────────────────────────────

  protected showSeenReceipt(message: ChatMessage): boolean {
    if (!this.selectedConversation) return false;
    if (!message.isOwn || message.conversationId !== this.selectedConversation.id || !message.seenBy?.length) return false;
    const latestOwn = [...this.activeMessages].reverse().find((m) => m.isOwn);
    return latestOwn?.id === message.id;
  }

  protected getSeenAvatars(message: ChatMessage): SeenReceipt[] {
    return (message.seenBy ?? []).slice(0, 3);
  }

  protected getSeenTooltip(message: ChatMessage): string {
    if (!message.seenBy?.length) return '';
    return `Seen by ${message.seenBy.map((s) => s.name).join(', ')}`;
  }

  // ─── Permissions ──────────────────────────────────────────────────────────────

  protected canRemoveGroupMember(member: GroupMember): boolean {
    const settings = this.selectedGroupSettings;
    if (!settings) return false;
    const currentRole = this.getCurrentUserRole(settings);
    if (!currentRole || member.role === 'OWNER' || member.id === this.currentUserId) return false;
    if (currentRole === 'OWNER') return true;
    return currentRole === 'ADMIN' && member.role === 'MEMBER';
  }

  protected canPromoteGroupMember(member: GroupMember): boolean {
    return this.canCurrentUserManageRoles && member.role === 'MEMBER';
  }

  protected canDemoteGroupMember(member: GroupMember): boolean {
    return this.canCurrentUserManageRoles && member.role === 'ADMIN';
  }

  protected roleLabel(role: GroupRole): string {
    if (role === 'OWNER') return 'Owner';
    if (role === 'ADMIN') return 'Admin';
    return 'Member';
  }

  // ─── Track fns ────────────────────────────────────────────────────────────────

  protected trackSeenAvatar(_: number, item: SeenReceipt): string { return item.userId; }
  protected trackConversation(_: number, item: Conversation): string { return item.id; }
  protected trackMessage(_: number, item: ChatMessage): string { return item.id; }

  // ─── Private helpers ──────────────────────────────────────────────────────────

  protected trackUserSearch(_: number, item: GroupMemberOption): string {
    return item.id;
  }

  private getCurrentUserRole(settings: GroupSettings): GroupRole | null {
    return settings.members.find((m) => m.id === this.currentUserId)?.role ?? null;
  }

  private createClientId(): string {
    if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') return crypto.randomUUID();
    return `id-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
  }

  // ─── End-to-end encryption helpers ─────────────────────────────────────────────
  /** Decrypt an encrypted message in place (DIRECT only). No-op for plaintext. */
  private decryptMessage(msg: ChatMessage, otherUserId?: string): void {
    if (!this.cryptoService.isEncrypted(msg.text)) return;
    const wire = msg.text;
    if (!otherUserId) { msg.text = '🔒 Tin nhắn đã mã hoá'; return; }
    msg.text = '🔒 Đang giải mã…';
    this.cryptoService.decryptFrom(otherUserId, wire).then((pt) => {
      msg.text = pt ?? '🔒 [Không giải mã được]';
    });
  }

  /** Conversation-list preview: decrypt encrypted text in place (we hold the key for DIRECT chats). */
  private decryptPreview(c: Conversation): void {
    if (!this.cryptoService.isEncrypted(c.lastMessage)) return;
    const wire = c.lastMessage;
    if (c.isGroup || !c.participantId) { c.lastMessage = '🔒 Tin nhắn đã mã hoá'; return; }
    this.cryptoService.decryptFrom(c.participantId, wire).then((pt) => {
      c.lastMessage = pt ?? '🔒 Tin nhắn đã mã hoá';
    });
  }
}
