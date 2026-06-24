import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {environment} from '../../../environments/environments';

@Injectable({
  providedIn: 'root'
})
export class RegisterService {

  private baseUrl = `${environment.apiUrl}/auth/register`;

  constructor(private http: HttpClient) { }

  register(formData: FormData): Observable<any> {
    // Send FormData without overriding Content-Type
    // Browser will automatically set Content-Type: multipart/form-data with proper boundary
    return this.http.post(this.baseUrl, formData);
  }
}
