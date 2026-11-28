import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router, withComponentInputBinding } from '@angular/router';
import { App } from './app';
import { routes } from './app.routes';
import { AuthService } from './core/services/auth.service';

describe('App', () => {
  beforeEach(async () => {
    sessionStorage.clear();
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter(routes, withComponentInputBinding())
      ],
    }).compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(App);
    const app = fixture.componentInstance;
    expect(app).toBeTruthy();
  });

  it('redirects an unauthenticated visitor to the login page', async () => {
    const fixture = TestBed.createComponent(App);
    await TestBed.inject(Router).navigateByUrl('/');
    fixture.detectChanges(false);
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('h2')?.textContent).toContain('Inicia sesión');
  });

  it('allows an authenticated visitor to open the dashboard', async () => {
    const fixture = TestBed.createComponent(App);
    TestBed.inject(AuthService).setAccessToken('test-token');
    await TestBed.inject(Router).navigateByUrl('/dashboard');
    fixture.detectChanges(false);
    const http = TestBed.inject(HttpTestingController);
    http.expectOne('http://localhost:8080/api/v1/users/me').flush({
      data: { id: 1, fullName: 'Test User', email: 'test@example.com', createdAt: '2026-01-01T00:00:00Z' }
    });
    http.expectOne('http://localhost:8080/api/v1/receipts/statistics').flush({
      data: { expensesByCurrency: [], expensesByMonth: [], expensesByStore: [], mostPurchasedProducts: [] }
    });
    http.expectOne((request) =>
      request.url === 'http://localhost:8080/api/v1/receipts/history' &&
      request.params.get('page') === '0' &&
      request.params.get('size') === '5'
    ).flush({ data: { content: [], page: 0, size: 5, totalElements: 0, totalPages: 0, first: true, last: true } });
    fixture.detectChanges(false);
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('h1')?.textContent).toContain('Hola, qué bueno verte');
    expect(compiled.textContent).toContain('Gastos por mes');
    http.verify();
  });

  it('loads the analysis, history, detail, products, statistics and profile routes', async () => {
    const fixture = TestBed.createComponent(App);
    TestBed.inject(AuthService).setAccessToken('test-token');
    const router = TestBed.inject(Router);
    const http = TestBed.inject(HttpTestingController);
    const profileResponse = {
      data: { id: 1, fullName: 'Test User', email: 'test@example.com', createdAt: '2026-01-01T00:00:00Z' }
    };

    await router.navigateByUrl('/receipts/analyze');
    fixture.detectChanges(false);
    http.expectOne('http://localhost:8080/api/v1/users/me').flush(profileResponse);
    fixture.detectChanges(false);
    expect((fixture.nativeElement as HTMLElement).querySelector('h1')?.textContent).toContain('Analiza un recibo');

    await router.navigateByUrl('/receipts');
    fixture.detectChanges(false);
    http.expectOne((request) =>
      request.url === 'http://localhost:8080/api/v1/receipts/history' &&
      request.params.get('size') === '10'
    ).flush({
      data: { content: [], page: 0, size: 10, totalElements: 0, totalPages: 0, first: true, last: true }
    });
    fixture.detectChanges(false);
    expect((fixture.nativeElement as HTMLElement).querySelector('h1')?.textContent).toContain('Historial de recibos');

    await router.navigateByUrl('/receipts/1');
    fixture.detectChanges(false);
    http.expectOne('http://localhost:8080/api/v1/receipts/1').flush({
      data: { id: 1, storeName: 'Tienda', purchaseDate: '2026-01-01', total: 10, currency: 'PEN', createdAt: '2026-01-01T00:00:00Z' }
    });
    http.expectOne('http://localhost:8080/api/v1/receipts/1/products').flush({ data: [] });
    await fixture.whenStable();
    fixture.detectChanges(false);
    expect((fixture.nativeElement as HTMLElement).querySelector('h1')?.textContent).toContain('Tienda');

    await router.navigateByUrl('/products');
    fixture.detectChanges(false);
    http.expectOne((request) =>
      request.url === 'http://localhost:8080/api/v1/receipts/history' &&
      request.params.get('size') === '100'
    ).flush({
      data: { content: [], page: 0, size: 100, totalElements: 0, totalPages: 0, first: true, last: true }
    });
    fixture.detectChanges(false);
    expect((fixture.nativeElement as HTMLElement).querySelector('h1')?.textContent).toContain('Productos');

    await router.navigateByUrl('/statistics');
    fixture.detectChanges(false);
    http.expectOne('http://localhost:8080/api/v1/receipts/statistics').flush({
      data: { expensesByCurrency: [], expensesByMonth: [], expensesByStore: [], mostPurchasedProducts: [] }
    });
    fixture.detectChanges(false);
    expect((fixture.nativeElement as HTMLElement).querySelector('h1')?.textContent).toContain('Estadísticas');

    await router.navigateByUrl('/profile');
    fixture.detectChanges(false);
    expect((fixture.nativeElement as HTMLElement).querySelector('h1')?.textContent).toContain('Mi perfil');
    http.verify();
  });
});
