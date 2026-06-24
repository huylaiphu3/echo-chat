import { Injectable } from '@angular/core';
import { HttpHandler, HttpInterceptor, HttpRequest } from '@angular/common/http';
import { throwError } from 'rxjs';
import { catchError, switchMap } from 'rxjs/operators';
import { LoginService } from '../core/services/login.service';

@Injectable()
export class AuthInterceptor implements HttpInterceptor {

  constructor(private loginService: LoginService) {}

  intercept = (req: HttpRequest<any>, next: HttpHandler) => {
    // Do not retry refresh endpoint itself to avoid infinite 401 loops.
    if (req.url.includes('/auth/refresh')) {
      return next.handle(this.addToken(req));
    }

    return next.handle(this.addToken(req)).pipe(
      catchError(error => {

        if (error.status === 401) {
          return this.loginService.refresh().pipe(
            switchMap((res: any) => {

              const newToken = res?.body?.data?.accessToken;
              if (!newToken) {
                this.loginService.clear();
                return throwError(() => error);
              }
              this.loginService.setAccessToken(newToken);

              return next.handle(this.addToken(req));
            }),
            catchError((refreshError) => {
              this.loginService.clear();
              return throwError(() => refreshError);
            })
          );
        }

        return throwError(() => error);
      })
    );
  }

  private addToken(req: HttpRequest<any>) {
    const token = this.loginService.getAccessToken();

    // Skip withCredentials for public auth routes (register, login) to avoid CORS issues with multipart
    const isPublicAuthRoute = req.url.includes('/auth/register') || req.url.includes('/auth/login');
    const baseRequest = req.clone({ withCredentials: !isPublicAuthRoute });

    if (token) {
      const userId = this.extractUserIdFromToken(token);
      const headers: Record<string, string> = {
        Authorization: `Bearer ${token}`,
      };

      // Some chat endpoints require X-User-Id explicitly.
      if (userId) {
        headers['X-User-Id'] = userId;
      }

      return baseRequest.clone({
        setHeaders: headers,
      });
    }

    return baseRequest;
  }

  private extractUserIdFromToken(token: string): string | null {
    try {
      const parts = token.split('.');
      if (parts.length < 2) {
        return null;
      }

      const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
      const normalizedBase64 = base64.padEnd(base64.length + ((4 - (base64.length % 4)) % 4), '=');
      const payload = JSON.parse(atob(normalizedBase64));
      return payload?.sub ?? payload?.userId ?? payload?.id ?? null;
    } catch {
      return null;
    }
  }
}
