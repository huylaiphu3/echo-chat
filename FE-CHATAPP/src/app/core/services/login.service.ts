import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable } from 'rxjs';
import { environment } from '../../../environments/environments';

@Injectable({
  providedIn: 'root'
})
export class LoginService {
  private readonly localTokenKey = 'chat_access_token';
  private readonly sessionTokenKey = 'chat_access_token_session';
  private readonly userIdKey = 'chat_user_id';
  private accessToken: string | null = null;
  private userId: string | null = null;
  private readonly authStateSubject = new BehaviorSubject<boolean>(false);
  readonly authState$ = this.authStateSubject.asObservable();

  constructor(private http: HttpClient ) {
    this.accessToken = this.readTokenFromStorage();
    this.authStateSubject.next(Boolean(this.accessToken));
  }

  getUseUserId() {
    this.userId = localStorage.getItem(this.userIdKey);
    return this.userId;
  }

  setAccessToken(token: string, remember = false): void {
    this.accessToken = token;
    this.authStateSubject.next(Boolean(token));

    this.getUserId().subscribe({
      next: (response) => {
        this.userId = response.data;
        localStorage.setItem(this.userIdKey, this.userId!);
      },
      error: (error) => {
        console.error('Failed to get user ID:', error);
      }
    });

    if (remember) {
      localStorage.setItem(this.localTokenKey, token);
      sessionStorage.removeItem(this.sessionTokenKey);
      return;
    }

    sessionStorage.setItem(this.sessionTokenKey, token);
    localStorage.removeItem(this.localTokenKey);
  }

  getAccessToken(): string | null {
    if (this.accessToken) {
      return this.accessToken;
    }

    this.accessToken = this.readTokenFromStorage();
    this.authStateSubject.next(Boolean(this.accessToken));
    return this.accessToken;
  }

  clear(): void {
    this.accessToken = null;
    this.userId = null;
    this.authStateSubject.next(false);
    localStorage.removeItem(this.localTokenKey);
    localStorage.removeItem(this.userIdKey);
    sessionStorage.removeItem(this.sessionTokenKey);
  }

  private baseUrl = `${environment.apiUrl}/auth/login`;

  login(login: any): Observable<any> {
    return this.http.post(`${this.baseUrl}`, login, { observe: 'response', withCredentials: true });
  }

  refresh(): Observable<any> {
    return this.http.post(`${environment.apiUrl}/auth/refresh`, {}, { observe: 'response', withCredentials: true });
  }

  private readTokenFromStorage(): string | null {
    return localStorage.getItem(this.localTokenKey) ?? sessionStorage.getItem(this.sessionTokenKey);
  }

  getUserId(): Observable<any> {
    return this.http.get(`${environment.apiUrl}/auth/get/user/id/by/token`, { withCredentials: true });
  }
}
