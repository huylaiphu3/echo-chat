import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';
import {environment} from '../../../environments/environments';

export interface SendMessageDTO {
  conversationId: string;
  replyToMessageId: string | null;
  messageType: string;
  content: string;
}

@Injectable({
  providedIn: 'root'
})
export class MessageService {
  private baseUrl = `${environment.apiUrl}`;
  constructor(private http: HttpClient) { }

  getMessages (conversationId : string) : Observable<any> {
    return this.http.get(`${this.baseUrl}/chat/get-messages/${conversationId}`);
  }
  sendMessage (message : SendMessageDTO) : Observable<any> {
    return this.http.post(`${this.baseUrl}/chat/send/message`, message);
  }
  readMessage (conversationId : string) : Observable<any> {
    return this.http.get(`${this.baseUrl}/chat/read/all/message/by/userId-and-conversationId/${conversationId}`);
  }
}
