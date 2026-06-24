import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environments';

@Injectable({
  providedIn: 'root'
})
export class GroupService {
  private baseUrl = `${environment.apiUrl}/chat`;

  constructor(private http: HttpClient) {}

  createGroup(newGroup: FormData): Observable<any> {
    return this.http.post<any>(this.baseUrl + '/create-conversation-group', newGroup, { withCredentials: true });
  }
}
