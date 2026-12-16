import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators
} from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import { ApiResponse } from '../../shared/models/api-response.model';
import { AppIconComponent } from '../../shared/components/app-icon.component';
import { ThemeToggleComponent } from '../../shared/components/theme-toggle.component';

type Action = 'verify-email' | 'reset-password';

function exceedsPasswordByteLimit(value: string): boolean {
  return new TextEncoder().encode(value).length > 72;
}

const passwordByteLimit: ValidatorFn = (control: AbstractControl): ValidationErrors | null =>
  typeof control.value === 'string' && exceedsPasswordByteLimit(control.value)
    ? { maxUtf8Bytes: true }
    : null;

@Component({
  selector: 'app-auth-action',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, AppIconComponent, ThemeToggleComponent],
  template: `
    <main class="action-page">
      <app-theme-toggle class="action-theme-toggle" />
      <section class="action-card ui-card" aria-labelledby="action-title">
        <a class="action-brand" routerLink="/auth" aria-label="Volver a Receiptly">
          Receipt<span>·</span>ly
        </a>
        <p class="action-eyebrow">Seguridad de tu cuenta</p>
        <h1 id="action-title">{{ action === 'verify-email' ? 'Verifica tu correo' : 'Crea una contraseña nueva' }}</h1>

        @if (loading) {
          <div class="action-status" role="status">
            <span class="action-spinner" aria-hidden="true"></span>
            {{ action === 'verify-email' ? 'Estamos verificando tu correo…' : 'Guardando…' }}
          </div>
        } @else if (message) {
          <div class="ui-notice" [class.ui-notice-success]="success" [class.ui-notice-error]="!success" [attr.role]="success ? 'status' : 'alert'">
            <app-icon [name]="success ? 'check' : 'alert'" />
            {{ message }}
          </div>
        }

        @if (action === 'reset-password' && !success && token) {
          <form [formGroup]="form" (ngSubmit)="submitPasswordReset()" novalidate>
            <div class="action-field">
              <label for="new-password">Nueva contraseña</label>
              <input
                id="new-password"
                type="password"
                formControlName="password"
                autocomplete="new-password"
                minlength="8"
                maxlength="72"
                [attr.aria-invalid]="passwordError ? 'true' : null"
                aria-describedby="new-password-error"
              />
              @if (passwordError) {
                <span id="new-password-error" class="action-error">{{ passwordError }}</span>
              }
            </div>
            <div class="action-field">
              <label for="confirm-password">Confirma la contraseña</label>
              <input
                id="confirm-password"
                type="password"
                formControlName="confirmation"
                autocomplete="new-password"
                maxlength="72"
                [attr.aria-invalid]="confirmationError ? 'true' : null"
                aria-describedby="confirm-password-error"
              />
              @if (confirmationError) {
                <span id="confirm-password-error" class="action-error">{{ confirmationError }}</span>
              }
            </div>
            <button class="ui-button ui-button--primary ui-button--lg action-submit" type="submit" [disabled]="loading" [attr.aria-busy]="loading">
              @if (loading) {
                <span class="action-spinner" aria-hidden="true"></span>
                Guardando…
              } @else {
                Actualizar contraseña
              }
            </button>
          </form>
        }

        @if (success || action === 'verify-email' || !token) {
          <a class="ui-button ui-button--secondary ui-button--md action-back" routerLink="/auth">
            Ir a iniciar sesión
          </a>
        }
      </section>
    </main>
  `,
  styles: [`
    :host { display: block; min-height: 100%; }
    .action-page { min-height: 100vh; display: grid; place-items: center; padding: 32px 20px; background: var(--studio-bg); }
    .action-theme-toggle { position: fixed; top: 20px; right: 20px; }
    .action-card { width: min(100%, 480px); padding: clamp(24px, 6vw, 44px); border-radius: 28px; backdrop-filter: blur(24px); background: var(--surface-glass); }
    .action-brand { display: inline-block; margin-bottom: 28px; color: var(--text); font-family: 'Plus Jakarta Sans', sans-serif; font-size: 22px; font-weight: 700; text-decoration: none; }
    .action-brand span { color: var(--muted); }
    .action-eyebrow { color: var(--muted); font-family: 'JetBrains Mono', monospace; font-size: 11px; font-weight: 500; letter-spacing: .12em; text-transform: uppercase; }
    h1 { margin: 8px 0 16px; color: var(--text); font-size: clamp(26px, 6vw, 32px); letter-spacing: -.03em; }
    .action-status { display: flex; align-items: center; gap: 12px; padding: 20px 0; color: var(--muted); }
    .action-spinner { width: 18px; height: 18px; border: 2px solid var(--border); border-top-color: var(--primary); border-radius: 50%; animation: action-spin .7s linear infinite; }
    .action-field { display: grid; gap: 8px; margin: 20px 0; }
    .action-field label { color: var(--text); font-size: 13px; font-weight: 600; }
    .action-field input { width: 100%; min-height: 46px; border: 0; border-bottom: 1.5px solid var(--border-strong); border-radius: 0; padding: 0 2px; background: transparent; color: var(--text); }
    .action-field input:focus-visible { outline: none; border-bottom-color: var(--primary); }
    .action-error { color: var(--danger); font-size: 13px; }
    .action-submit, .action-back { width: 100%; margin-top: 16px; }
    @keyframes action-spin { to { transform: rotate(360deg); } }
    @media (prefers-reduced-motion: reduce) { .action-spinner { animation: none; } }
  `]
})
export class AuthActionComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);
  private readonly formBuilder = inject(FormBuilder);
  private readonly changeDetector = inject(ChangeDetectorRef);

  protected action: Action = 'verify-email';
  protected token = '';
  protected loading = false;
  protected success = false;
  protected message = '';

  protected readonly form = this.formBuilder.nonNullable.group({
    password: ['', [
      Validators.required,
      Validators.minLength(8),
      Validators.maxLength(72),
      passwordByteLimit
    ]],
    confirmation: ['', [Validators.required, Validators.maxLength(72)]]
  });

  ngOnInit(): void {
    this.action = this.route.snapshot.data['action'] === 'reset-password'
      ? 'reset-password'
      : 'verify-email';
    this.token = this.route.snapshot.queryParamMap.get('token') ?? '';
    if (!this.token) {
      this.message = 'El enlace no es válido o ya venció. Solicita uno nuevo.';
      return;
    }
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { token: null },
      queryParamsHandling: 'merge',
      replaceUrl: true
    });

    if (this.action === 'verify-email') {
      this.loading = true;
      this.auth
        .verifyEmail({ token: this.token })
        .pipe(finalize(() => this.finishRequest()))
        .subscribe({
          next: (response) => {
            this.success = true;
            this.message = response.message;
          },
          error: (error: unknown) => this.handleError(error)
        });
    }
  }

  protected get passwordError(): string {
    const control = this.form.controls.password;
    if (!control.touched) return '';
    if (control.hasError('required')) return 'Ingresa una contraseña.';
    if (control.hasError('minlength')) return 'Utiliza al menos 8 caracteres.';
    if (control.hasError('maxlength')) return 'La contraseña no puede superar 72 caracteres.';
    if (control.hasError('maxUtf8Bytes')) return 'La contraseña no puede superar 72 bytes UTF-8.';
    return '';
  }

  protected get confirmationError(): string {
    const confirmation = this.form.controls.confirmation;
    if (!confirmation.touched) return '';
    if (confirmation.hasError('required')) return 'Confirma la contraseña.';
    return confirmation.value === this.form.controls.password.value ? '' : 'Las contraseñas no coinciden.';
  }

  protected submitPasswordReset(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.confirmationError || this.loading || !this.token) return;

    this.loading = true;
    this.message = '';
    this.auth
      .resetPassword({
        token: this.token,
        password: this.form.controls.password.value
      })
      .pipe(finalize(() => this.finishRequest()))
      .subscribe({
        next: (response) => {
          this.success = true;
          this.message = response.message;
        },
        error: (error: unknown) => this.handleError(error)
      });
  }

  private finishRequest(): void {
    this.loading = false;
    this.changeDetector.markForCheck();
  }

  private handleError(error: unknown): void {
    this.success = false;
    this.message = error instanceof HttpErrorResponse
      ? (error.error as Partial<ApiResponse<unknown>> | null)?.message
        ?? 'No se pudo completar la solicitud. Intenta nuevamente.'
      : 'No se pudo completar la solicitud. Intenta nuevamente.';
    this.changeDetector.markForCheck();
  }
}
