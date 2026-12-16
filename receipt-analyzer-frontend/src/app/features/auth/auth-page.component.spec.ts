import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { jwtInterceptor } from '../../core/interceptors/jwt.interceptor';
import { AuthPageComponent } from './auth-page.component';

@Component({
  standalone: true,
  template: ''
})
class DashboardTestComponent {}

describe('AuthPageComponent', () => {
  let httpTestingController: HttpTestingController;

  beforeEach(async () => {
    sessionStorage.clear();
    await TestBed.configureTestingModule({
      imports: [AuthPageComponent],
      providers: [
        provideHttpClient(withInterceptors([jwtInterceptor])),
        provideHttpClientTesting(),
        provideRouter([{ path: 'dashboard', component: DashboardTestComponent }])
      ]
    }).compileComponents();
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTestingController.verify();
    sessionStorage.clear();
  });

  it('submits the backend login contract, stores its JWT, and navigates to dashboard', async () => {
    const fixture = TestBed.createComponent(AuthPageComponent);
    fixture.detectChanges();

    setInput(fixture.nativeElement, '#login-email', 'client@example.com');
    setInput(fixture.nativeElement, '#login-password', 'StrongPass123!');
    submitForm(fixture.nativeElement, 'form');

    const request = httpTestingController.expectOne('/api/v1/auth/login');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      email: 'client@example.com',
      password: 'StrongPass123!'
    });

    request.flush({
      timestamp: new Date().toISOString(),
      status: 200,
      message: 'Login successful',
      data: {
        accessToken: 'signed-jwt',
        tokenType: 'Bearer',
        expiresAt: new Date(Date.now() + 60_000).toISOString()
      },
      errors: {}
    });

    await fixture.whenStable();
    expect(TestBed.inject(AuthService).getAccessToken()).toBe('signed-jwt');
    expect(TestBed.inject(Router).url).toBe('/dashboard');
  });

  it('submits the backend registration fields and switches to login after success', async () => {
    const fixture = TestBed.createComponent(AuthPageComponent);
    fixture.detectChanges();

    const modeButtons = fixture.nativeElement.querySelectorAll('.mode-switch button');
    (modeButtons[1] as HTMLButtonElement).click();
    fixture.detectChanges();

    setInput(fixture.nativeElement, '#register-name', 'Receipt Client');
    setInput(fixture.nativeElement, '#register-email', '  Client@Gmail.com  ');
    setInput(fixture.nativeElement, '#register-password', 'StrongPass123!');
    setInput(fixture.nativeElement, '#register-confirm-password', 'StrongPass123!');
    submitForm(fixture.nativeElement, 'form');

    const request = httpTestingController.expectOne('/api/v1/auth/register');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      fullName: 'Receipt Client',
      email: 'client@gmail.com',
      password: 'StrongPass123!'
    });

    request.flush({
      timestamp: new Date().toISOString(),
      status: 201,
      message: 'Cuenta creada. Ya puedes iniciar sesión.',
      data: {
        id: 8,
        fullName: 'Receipt Client',
        email: 'client@gmail.com',
        role: 'CLIENTE',
        createdAt: new Date().toISOString()
      },
      errors: {}
    });

    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('#login-email')?.value).toBe('client@gmail.com');
    expect(fixture.nativeElement.textContent).toContain('Cuenta creada. Ya puedes iniciar sesión.');
    expect(TestBed.inject(AuthService).getAccessToken()).toBeNull();
  });

  it('rejects non-Gmail addresses before sending registration to the API', () => {
    const fixture = TestBed.createComponent(AuthPageComponent);
    fixture.detectChanges();

    const modeButtons = fixture.nativeElement.querySelectorAll('.mode-switch button');
    (modeButtons[1] as HTMLButtonElement).click();
    fixture.detectChanges();

    setInput(fixture.nativeElement, '#register-name', 'Receipt Client');
    setInput(fixture.nativeElement, '#register-email', 'client@hotmail.com');
    setInput(fixture.nativeElement, '#register-password', 'StrongPass123!');
    setInput(fixture.nativeElement, '#register-confirm-password', 'StrongPass123!');
    submitForm(fixture.nativeElement, 'form');
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain(
      'Solo se permiten cuentas de correo Gmail (@gmail.com).'
    );
    httpTestingController.expectNone('/api/v1/auth/register');
  });

  it('requests password recovery without revealing whether the email exists', () => {
    const fixture = TestBed.createComponent(AuthPageComponent);
    fixture.detectChanges();

    setInput(fixture.nativeElement, '#login-email', 'client@example.com');
    fixture.nativeElement.querySelector('.recovery-link')?.dispatchEvent(
      new Event('click', { bubbles: true })
    );
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('#recovery-email')?.value).toBe('client@example.com');
    submitForm(fixture.nativeElement, 'form');

    const request = httpTestingController.expectOne('/api/v1/auth/forgot-password');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ email: 'client@example.com' });
    request.flush({
      timestamp: new Date().toISOString(),
      status: 202,
      message: 'Si el correo está asociado a una cuenta, recibirás instrucciones para recuperar el acceso.',
      data: null,
      errors: {}
    });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain(
      'Si el correo está asociado a una cuenta, recibirás instrucciones'
    );
  });

  it('does not send registration when passwords do not match', () => {
    const fixture = TestBed.createComponent(AuthPageComponent);
    fixture.detectChanges();

    const modeButtons = fixture.nativeElement.querySelectorAll('.mode-switch button');
    (modeButtons[1] as HTMLButtonElement).click();
    fixture.detectChanges();

    setInput(fixture.nativeElement, '#register-name', 'Receipt Client');
    setInput(fixture.nativeElement, '#register-email', 'client@gmail.com');
    setInput(fixture.nativeElement, '#register-password', 'StrongPass123!');
    setInput(fixture.nativeElement, '#register-confirm-password', 'OtherPass123!');
    submitForm(fixture.nativeElement, 'form');
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Las contraseñas no coinciden.');
    httpTestingController.expectNone('/api/v1/auth/register');
  });

  it('displays field validation errors returned by Spring Boot', () => {
    const fixture = TestBed.createComponent(AuthPageComponent);
    fixture.detectChanges();

    const modeButtons = fixture.nativeElement.querySelectorAll('.mode-switch button');
    (modeButtons[1] as HTMLButtonElement).click();
    fixture.detectChanges();

    setInput(fixture.nativeElement, '#register-name', 'Receipt Client');
    setInput(fixture.nativeElement, '#register-email', 'client@gmail.com');
    setInput(fixture.nativeElement, '#register-password', 'StrongPass123!');
    setInput(fixture.nativeElement, '#register-confirm-password', 'StrongPass123!');
    submitForm(fixture.nativeElement, 'form');

    const request = httpTestingController.expectOne('/api/v1/auth/register');
    request.flush(
      {
        timestamp: new Date().toISOString(),
        status: 400,
        message: 'Request validation failed',
        data: null,
        errors: { fullName: 'no debe estar vacío' }
      },
      { status: 400, statusText: 'Bad Request' }
    );
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Nombre: no debe estar vacío');
  });
});

function setInput(root: HTMLElement, selector: string, value: string): void {
  const input = root.querySelector(selector) as HTMLInputElement;
  input.value = value;
  input.dispatchEvent(new Event('input', { bubbles: true }));
  input.dispatchEvent(new Event('blur', { bubbles: true }));
}

function submitForm(root: HTMLElement, selector: string): void {
  root.querySelector(selector)?.dispatchEvent(new Event('submit', { bubbles: true, cancelable: true }));
}
