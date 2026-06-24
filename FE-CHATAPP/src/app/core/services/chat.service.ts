import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environments';

@Injectable({ providedIn: 'root' })
export class ChatService {
  private baseUrl = `${environment.apiUrl}/chat`;

  constructor(private http: HttpClient) {}

  getConversations(): Observable<any> {
    return this.http.get(`${this.baseUrl}/get/conversations`, { withCredentials: true });
  }

  getGroupMemberOption(): Observable<any> {
    return this.http.get(`${this.baseUrl}/get-group-member-option`);
  }

  getGroupSettingConversations(): Observable<any> {
    return this.http.get(`${this.baseUrl}/get/group-setting`);
  }

  getMessages(conversationId: string): Observable<any> {
    return this.http.get(`${this.baseUrl}/get-messages/${conversationId}`);
  }

  sendMessage(conversationId: string, content: string, messageType = 'TEXT', replyToMessageId?: string): Observable<any> {
    return this.http.post(`${this.baseUrl}/send/message`, {
      conversationId,
      content,
      messageType,
      replyToMessageId: replyToMessageId ?? null,
    });
  }

  readAllMessages(conversationId: string): Observable<any> {
    return this.http.get(`${this.baseUrl}/read/all/message/by/userId-and-conversationId/${conversationId}`);
  }

  createGroup(name: string, memberIds: string[], avatarUrl = ''): Observable<any> {
    return this.http.post(`${this.baseUrl}/create-conversation-group`, { name, memberIds, avatarUrl });
  }

  addMembersToGroup(groupId: string, memberIds: string[]): Observable<any> {
    return this.http.post(`${this.baseUrl}/add-members-group`, { groupId, memberIds, role: 'MEMBER' });
  }

  removeMemberFromGroup(groupId: string, memberIdList: string[]): Observable<any> {
    return this.http.post(`${this.baseUrl}/remove-member-group`, { groupId, memberIdList });
  }

  searchUsers(keyword: string): Observable<any> {
    return this.http.get(`${this.baseUrl}/search-users`, { params: { keyword } });
  }

  createDirectConversation(targetUserId: string): Observable<any> {
    return this.http.post(`${this.baseUrl}/direct/create-or-open`, { targetUserId });
  }

  sendTypingStatus(conversationId: string, isTyping: boolean): Observable<any> {
    return this.http.post(`${this.baseUrl}/typing`, { conversationId, isTyping });
  }

  pingPresence(): Observable<any> {
    return this.http.post(`${environment.apiUrl}/redis/ping`, {});
  }

  // WebRTC 1-1 call signaling relay (OFFER | ANSWER | ICE | END | REJECT)
  sendCallSignal(toUserId: string, conversationId: string, signalType: string, payload: string): Observable<any> {
    return this.http.post(`${this.baseUrl}/call/signal`, { toUserId, conversationId, signalType, payload });
  }
}
