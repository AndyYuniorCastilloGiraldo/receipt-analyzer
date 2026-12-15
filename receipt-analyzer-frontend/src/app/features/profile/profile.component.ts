import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { ProfileApiService } from '../../core/services/profile-api.service';
import { UserProfile } from '../../shared/models/user-profile.model';
import { httpErrorMessage } from '../../shared/utils/http-error-message';
import { AppIconComponent } from '../../shared/components/app-icon.component';
import { RevealDirective } from '../../shared/directives/reveal.directive';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [DatePipe, RouterLink, AppIconComponent, RevealDirective],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.scss'
})
export class ProfileComponent implements OnInit {
  private readonly profileApi = inject(ProfileApiService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly changeDetector = inject(ChangeDetectorRef);

  protected profile?: UserProfile;
  protected loading = true;
  protected errorMessage = '';

  ngOnInit(): void {
    this.loadProfile();
  }

  protected loadProfile(retry = false): void {
    if (retry) {
      this.profileApi.clear();
    }
    this.loading = true;
    this.errorMessage = '';
    this.profileApi.currentUser().subscribe({
      next: (response) => {
        this.profile = response.data;
        this.changeDetector.markForCheck();
      },
      error: (error: unknown) => {
        this.errorMessage = httpErrorMessage(error, 'No pudimos cargar tu perfil.');
        this.loading = false;
        this.changeDetector.markForCheck();
      },
      complete: () => {
        this.loading = false;
        this.changeDetector.markForCheck();
      }
    });
  }

  protected logout(): void {
    this.auth.logout();
    void this.router.navigateByUrl('/auth');
  }
}
