import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environments';

export interface UserProfile {
  fullName: string;
  email: string;
  phone: string;
  bio: string;
  avatar?: string;
}

export interface ProfileDTO {
  fullname: string;
  email: string;
  phone: string;
  bio: string;
  avatar?: string;
}

export interface ApiResponse<T> {
  data?: T;
  message?: string;
  success?: boolean;
}

export interface ChangePasswordDTO {
  oldPassword: string;
  newPassword: string;
}

@Injectable({
  providedIn: 'root'
})
export class ProfileService {
  private readonly baseUrl = `${environment.apiUrl}/auth`;

  constructor(private http: HttpClient) {}

  /**
   * Fetch user profile from API
   */
  getProfile(): Observable<ApiResponse<ProfileDTO>> {
    return this.http.get<ApiResponse<ProfileDTO>>(`${this.baseUrl}/get/profile`, { withCredentials: true });
  }

  /**
   * Update user profile with form data and avatar string
   * @param profile Profile form data
   */
  updateProfile(profile: UserProfile): Observable<ApiResponse<string>> {
    return this.http.post<ApiResponse<string>>(`${this.baseUrl}/change/profile`, {
      fullname: profile.fullName,
      email: profile.email,
      phone: profile.phone,
      bio: profile.bio,
      avatar: profile.avatar ?? ''
    }, {
      withCredentials: true
    });
  }

  /**
   * Change user password
   * @param passwordData Password change data
   */
  changePassword(passwordData: ChangePasswordDTO): Observable<ApiResponse<string>> {
    return this.http.post<ApiResponse<string>>(
      `${this.baseUrl}/change/password`,
      passwordData,
      { withCredentials: true }
    );
  }

}







