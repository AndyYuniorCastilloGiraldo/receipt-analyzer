import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { ReceiptAnalysisComponent } from './receipt-analysis.component';

describe('ReceiptAnalysisComponent', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ReceiptAnalysisComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('shows the backend 503 message and allows retrying the same image', () => {
    const fixture = TestBed.createComponent(ReceiptAnalysisComponent);
    Object.defineProperty(fixture.componentInstance, 'selectedFile', {
      value: new File(['receipt image'], 'receipt.png', { type: 'image/png' }),
      writable: true
    });
    fixture.detectChanges();

    fixture.nativeElement.querySelector('.analyze-button').click();
    const firstRequest = http.expectOne('http://localhost:8080/api/v1/ai/receipt-analysis/upload');
    firstRequest.flush({
      status: 503,
      message: 'El servicio de análisis está saturado.',
      data: null,
      errors: {}
    }, { status: 503, statusText: 'Service Unavailable' });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[role="alert"]').textContent)
      .toContain('El servicio de análisis está saturado.');
    const retryButton = fixture.nativeElement.querySelector('.analyze-button') as HTMLButtonElement;
    expect(retryButton.disabled).toBe(false);
    expect(retryButton.textContent).toContain('Reintentar análisis');

    retryButton.click();
    const retryRequest = http.expectOne('http://localhost:8080/api/v1/ai/receipt-analysis/upload');
    retryRequest.flush({
      status: 504,
      message: 'Gateway timeout',
      data: null,
      errors: {}
    }, { status: 504, statusText: 'Gateway Timeout' });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[role="alert"]').textContent)
      .toContain('Gemini tardó demasiado');
    expect(fixture.nativeElement.querySelector('.analyze-button').disabled).toBe(false);
  });
});
