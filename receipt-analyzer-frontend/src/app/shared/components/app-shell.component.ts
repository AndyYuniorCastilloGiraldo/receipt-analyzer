import { ChangeDetectorRef, Component, HostListener, OnInit, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { ProfileApiService } from '../../core/services/profile-api.service';
import { UserProfile } from '../models/user-profile.model';
import { ThemeToggleComponent } from './theme-toggle.component';
import { AppIconComponent, BrandLogoComponent } from './app-icon.component';

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, RouterOutlet, ThemeToggleComponent, AppIconComponent, BrandLogoComponent],
  templateUrl: './app-shell.component.html',
  styleUrl: './app-shell.component.scss'
})
export class AppShellComponent implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly profileApi = inject(ProfileApiService);
  private readonly router = inject(Router);
  private readonly changeDetector = inject(ChangeDetectorRef);

  protected profile?: UserProfile;
  protected scrolled = false;

  protected get sectionTitle(): string {
    const url = this.router.url;
    if (url.startsWith('/receipts')) return 'Recibos';
    if (url.startsWith('/products')) return 'Productos';
    if (url.startsWith('/statistics')) return 'Estadísticas';
    if (url.startsWith('/profile')) return 'Mi perfil';
    return 'Resumen';
  }

  protected get sectionSubtitle(): string {
    const subtitles: Record<string, string> = {
      Recibos: 'Cada compra y su detalle, siempre a la mano.',
      Productos: 'Lo que aparece en tus boletas, organizado.',
      Estadísticas: 'Una lectura clara de tus gastos.',
      'Mi perfil': 'Tus datos y acceso a Receiptly.',
      Resumen: 'Tus compras recientes y el gasto acumulado.'
    };
    return subtitles[this.sectionTitle];
  }

  protected get activeMobileIndex(): number {
    const url = this.router.url;
    if (url.startsWith('/receipts')) return 1;
    if (url.startsWith('/products')) return 2;
    if (url.startsWith('/statistics')) return 3;
    return 0;
  }

  @HostListener('window:scroll')
  protected onWindowScroll(): void {
    this.scrolled = window.scrollY > 8;
  }

  ngOnInit(): void {
    this.profileApi.currentUser().subscribe({
      next: (response) => {
        this.profile = response.data;
        this.changeDetector.markForCheck();
      },
      error: () => {
        this.profile = undefined;
        this.changeDetector.markForCheck();
      }
    });
  }

  protected logout(): void {
    this.auth.logout();
    void this.router.navigateByUrl('/auth');
  }
}
