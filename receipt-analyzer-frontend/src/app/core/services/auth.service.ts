import { Injectable, inject } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { ApiService } from './api.service';
import { ApiResponse } from '../../shared/models/api-response.model';
import { ProfileApiService } from './profile-api.service';
import {
  AuthToken,
  LoginRequest,
  RegisterRequest,
  RegisterResponse
} from '../../shared/models/auth-token.model';

const ACCESS_TOKEN_KEY = 'receipt-analyzer.access-token';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly api = inject(ApiService);
  private readonly profileApi = inject(ProfileApiService);

  login(request: LoginRequest): Observable<ApiResponse<AuthToken>> {
    this.profileApi.clear();
    return this.api.post<ApiResponse<AuthToken>>('auth/login', request).pipe(
      tap((response) => this.setAccessToken(response.data.accessToken))
    );
  }

  register(request: RegisterRequest): Observable<ApiResponse<RegisterResponse>> {
    return this.api.post<ApiResponse<RegisterResponse>>('auth/register', request);
  }

  getAccessToken(): string | null {
    return sessionStorage.getItem(ACCESS_TOKEN_KEY);
  }

  setAccessToken(token: string): void {
    sessionStorage.setItem(ACCESS_TOKEN_KEY, token);
  }

  clearAccessToken(): void {
    sessionStorage.removeItem(ACCESS_TOKEN_KEY);
    this.profileApi.clear();
  }

  logout(): void {
    this.clearAccessToken();
  }

  isAuthenticated(): boolean {
    return this.getAccessToken() !== null;
  }
}
