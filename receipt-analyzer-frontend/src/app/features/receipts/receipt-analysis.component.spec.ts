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

  it('renders optional merchant and product fields returned by the saved analysis', () => {
    const fixture = TestBed.createComponent(ReceiptAnalysisComponent);
    Object.defineProperty(fixture.componentInstance, 'selectedFile', {
      value: new File(['receipt image'], 'receipt.png', { type: 'image/png' }),
      writable: true
    });
    fixture.detectChanges();

    fixture.nativeElement.querySelector('.analyze-button').click();
    const request = http.expectOne('http://localhost:8080/api/v1/ai/receipt-analysis/upload');
    request.flush({
      status: 201,
      message: 'Receipt analyzed',
      data: {
        message: 'Receipt saved',
        receiptId: 7,
        receipt: {
          id: 7,
          storeName: 'Mercado',
          purchaseDate: '2026-01-15',
          total: 12.5,
          currency: 'PEN',
          createdAt: '2026-01-15T20:00:00Z',
          merchantTaxId: '20123456789',
          merchantAddress: 'Av. Comercio 123',
          purchaseTime: '14:32:10',
          receiptNumber: 'F001-123',
          receiptType: 'Factura',
          subtotal: 10.59,
          taxAmount: 1.91,
          discounts: 0,
          tip: 0,
          paymentMethod: 'Efectivo',
          observations: 'Venta mostrador',
          additionalData: { 'Caja': '04' }
        },
        products: [{
          id: 1,
          name: 'Manzana roja',
          quantity: 2,
          unit: 'kg',
          unitPrice: 5.3,
          subtotal: 10.6,
          discount: 0.01,
          taxAmount: 1.91,
          category: 'Frutas',
          additionalData: { origen: 'Local' }
        }]
      },
      errors: {}
    });
    fixture.detectChanges();

    const content = fixture.nativeElement.textContent as string;
    expect(content).toContain('20123456789');
    expect(content).toContain('F001-123');
    expect(content).toContain('Venta mostrador');
    expect(content).toContain('Manzana roja');
    expect(content).toContain('Frutas');
    expect(content).toContain('origen: Local');
  });
});
