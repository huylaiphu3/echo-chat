import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { HttpClient } from '@angular/common/http';
import {environment} from '../../../environments/environments';
@Injectable({
  providedIn: 'root'
})
export class RedisService {
  private baseUrl = `${environment.apiUrl}/redis/ping`;
  constructor(private http: HttpClient) { }

  ping (): Observable<any> {
    return this.http.post<Observable<any>>(this.baseUrl, {});
  }
}
