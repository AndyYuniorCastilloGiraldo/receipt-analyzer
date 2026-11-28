import { Injectable, inject } from '@angular/core';
import { Observable, shareReplay } from 'rxjs';
import { ApiService } from './api.service';
import { ApiResponse } from '../../shared/models/api-response.model';
import { UserProfile } from '../../shared/models/user-profile.model';

@Injectable({ providedIn: 'root' })
export class ProfileApiService {
  private readonly api = inject(ApiService);
  private profileRequest?: Observable<ApiResponse<UserProfile>>;

  currentUser(): Observable<ApiResponse<UserProfile>> {
    this.profileRequest ??= this.api
      .get<ApiResponse<UserProfile>>('users/me')
      .pipe(shareReplay({ bufferSize: 1, refCount: false }));
    return this.profileRequest;
  }

  clear(): void {
    this.profileRequest = undefined;
  }
}
