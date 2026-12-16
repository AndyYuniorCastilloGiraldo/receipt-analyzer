import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectorRef, Component, inject } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators
} from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import { ApiResponse } from '../../shared/models/api-response.model';
import { ThemeToggleComponent } from '../../shared/components/theme-toggle.component';
import { AppIconComponent, BrandLogoComponent } from '../../shared/components/app-icon.component';

type AuthMode = 'login' | 'register';

const passwordByteLimit: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const value = control.value;

  if (typeof value !== 'string' || value.length === 0) {
    return null;
  }

  return new TextEncoder().encode(value).length <= 72 ? null : { maxUtf8Bytes: true };
};

function passwordMatchValidator(passwordKey: string, confirmationKey: string): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const password = control.get(passwordKey)?.value;
    const confirmation = control.get(confirmationKey)?.value;
    return !confirmation || password === confirmation ? null : { passwordMismatch: true };
  };
}

const nonBlankValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null =>
  typeof control.value === 'string' && control.value.trim().length > 0 ? null : { required: true };

const gmailAddressValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const email = typeof control.value === 'string' ? control.value.trim().toLowerCase() : '';
  return !email || email.endsWith('@gmail.com') ? null : { gmailDomain: true };
};

@Component({
  selector: 'app-auth-page',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, ThemeToggleComponent, AppIconComponent, BrandLogoComponent],
  templateUrl: './auth-page.component.html',
  styleUrl: './auth-page.component.scss'
})
export class AuthPageComponent {
  private readonly formBuilder = inject(FormBuilder);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly changeDetector = inject(ChangeDetectorRef);

  protected mode: AuthMode = 'login';
  protected forgotPasswordMode = false;
  protected loading = false;
  protected showPassword = false;
  protected errorMessage = '';
  protected successMessage = '';

  protected readonly loginForm = this.formBuilder.nonNullable.group({
    email: ['', [nonBlankValidator, Validators.email, Validators.maxLength(254)]],
    password: ['', nonBlankValidator]
  });

  protected readonly recoveryForm = this.formBuilder.nonNullable.group({
    email: ['', [nonBlankValidator, Validators.email, Validators.maxLength(254)]]
  });

  protected readonly registerForm = this.formBuilder.nonNullable.group(
    {
      fullName: ['', [nonBlankValidator, Validators.maxLength(120)]],
      email: [
        '',
        [nonBlankValidator, Validators.email, Validators.maxLength(254), gmailAddressValidator]
      ],
      password: ['', [nonBlankValidator, Validators.minLength(8), passwordByteLimit]],
      confirmPassword: ['', nonBlankValidator]
    },
    { validators: passwordMatchValidator('password', 'confirmPassword') }
  );

  protected selectMode(mode: AuthMode): void {
    this.mode = mode;
    this.forgotPasswordMode = false;
    this.errorMessage = '';
    this.successMessage = '';
    this.showPassword = false;
  }

  protected showPasswordRecovery(): void {
    this.forgotPasswordMode = true;
    this.errorMessage = '';
    this.successMessage = '';
    this.recoveryForm.controls.email.setValue(this.loginForm.controls.email.value);
  }

  protected returnToLogin(): void {
    this.forgotPasswordMode = false;
    this.errorMessage = '';
    this.successMessage = '';
  }

  protected submitLogin(): void {
    if (this.loginForm.invalid || this.loading) {
      this.loginForm.markAllAsTouched();
      return;
    }

    this.loading = true;
    this.errorMessage = '';
    const { email, password } = this.loginForm.getRawValue();

    this.authService
      .login({ email: email.trim(), password })
      .pipe(
        finalize(() => {
          this.loading = false;
          this.changeDetector.markForCheck();
        })
      )
      .subscribe({
        next: () => {
          this.loginForm.reset();
          this.changeDetector.markForCheck();
          void this.router.navigateByUrl('/dashboard');
        },
        error: (error: unknown) => {
          this.handleRequestError(error);
          this.changeDetector.markForCheck();
        }
      });
  }

  protected submitRegistration(): void {
    this.normalizeRegistrationEmail();
    if (this.registerForm.invalid || this.loading) {
      this.registerForm.markAllAsTouched();
      return;
    }

    this.loading = true;
    this.errorMessage = '';
    const { fullName, email, password } = this.registerForm.getRawValue();

    this.authService
      .register({ fullName: fullName.trim(), email: email.trim().toLowerCase(), password })
      .pipe(
        finalize(() => {
          this.loading = false;
          this.changeDetector.markForCheck();
        })
      )
      .subscribe({
        next: (response) => {
          this.loginForm.controls.email.setValue(response.data.email);
          this.registerForm.reset();
          this.selectMode('login');
          this.successMessage = response.message;
          this.changeDetector.markForCheck();
        },
        error: (error: unknown) => {
          this.handleRequestError(error);
          this.changeDetector.markForCheck();
        }
      });
  }

  protected normalizeRegistrationEmail(): void {
    const emailControl = this.registerForm.controls.email;
    const normalizedEmail = emailControl.value.trim().toLowerCase();
    if (emailControl.value !== normalizedEmail) {
      emailControl.setValue(normalizedEmail);
    }
  }

  protected submitPasswordRecovery(): void {
    if (this.recoveryForm.invalid || this.loading) {
      this.recoveryForm.markAllAsTouched();
      return;
    }

    this.loading = true;
    this.errorMessage = '';
    this.successMessage = '';
    const email = this.recoveryForm.controls.email.value.trim();

    this.authService
      .requestPasswordRecovery({ email })
      .pipe(
        finalize(() => {
          this.loading = false;
          this.changeDetector.markForCheck();
        })
      )
      .subscribe({
        next: (response) => {
          this.successMessage = response.message;
          this.changeDetector.markForCheck();
        },
        error: (error: unknown) => {
          this.handleRequestError(error);
          this.changeDetector.markForCheck();
        }
      });
  }

  protected fieldError(
    form: AbstractControl,
    field: string
  ): string {
    const control = form.get(field);
    if (!control || !control.touched || !control.errors) {
      return '';
    }

    if (control.hasError('required')) {
      return 'Este campo es obligatorio.';
    }
    if (control.hasError('email')) {
      return 'Ingresa un correo electrónico válido.';
    }
    if (control.hasError('gmailDomain')) {
      return 'Solo se permiten cuentas de correo Gmail (@gmail.com).';
    }
    if (control.hasError('maxlength')) {
      return `El máximo permitido es ${control.getError('maxlength').requiredLength} caracteres.`;
    }
    if (control.hasError('minlength')) {
      return `Utiliza al menos ${control.getError('minlength').requiredLength} caracteres.`;
    }
    if (control.hasError('maxUtf8Bytes')) {
      return 'La contraseña no puede superar 72 bytes UTF-8.';
    }

    return '';
  }

  protected get confirmationError(): string {
    const confirmation = this.registerForm.controls.confirmPassword;
    if (!confirmation.touched) {
      return '';
    }

    if (confirmation.hasError('required')) {
      return 'Confirma tu contraseña.';
    }
    if (this.registerForm.hasError('passwordMismatch')) {
      return 'Las contraseñas no coinciden.';
    }

    return '';
  }

  private handleRequestError(error: unknown): void {
    if (!(error instanceof HttpErrorResponse)) {
      this.errorMessage = 'No se pudo completar la solicitud. Intenta nuevamente.';
      return;
    }

    const body = error.error as Partial<ApiResponse<unknown>> | null;
    const backendErrors = body?.errors;
    if (backendErrors && Object.keys(backendErrors).length > 0) {
      this.errorMessage = Object.entries(backendErrors)
        .map(([field, message]) => `${this.fieldLabel(field)}: ${message}`)
        .join(' ');
      return;
    }

    this.errorMessage = body?.message || 'No se pudo completar la solicitud. Intenta nuevamente.';
  }

  private fieldLabel(field: string): string {
    const labels: Record<string, string> = {
      fullName: 'Nombre',
      email: 'Correo',
      password: 'Contraseña'
    };
    return labels[field] ?? field;
  }
}
