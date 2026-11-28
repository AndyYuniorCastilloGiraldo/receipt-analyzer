import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { ReceiptDetailComponent } from './receipt-detail.component';

describe('ReceiptDetailComponent', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ReceiptDetailComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: { paramMap: of(convertToParamMap({ id: '7' })) }
        }
      ]
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('displays optional receipt and product fields returned by the API', () => {
    const fixture = TestBed.createComponent(ReceiptDetailComponent);
    fixture.detectChanges();

    http.expectOne('http://localhost:8080/api/v1/receipts/7').flush({
      status: 200,
      message: 'Receipt retrieved',
      data: {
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
        discounts: 0.1,
        tip: 0.5,
        paymentMethod: 'Efectivo',
        observations: 'Venta mostrador',
        additionalData: { Caja: '04' }
      },
      errors: {}
    });
    http.expectOne('http://localhost:8080/api/v1/receipts/7/products').flush({
      status: 200,
      message: 'Products retrieved',
      data: [{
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
      }],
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

  it('keeps older receipts valid without rendering empty optional fields', () => {
    const fixture = TestBed.createComponent(ReceiptDetailComponent);
    fixture.detectChanges();

    http.expectOne('http://localhost:8080/api/v1/receipts/7').flush({
      status: 200,
      message: 'Receipt retrieved',
      data: {
        id: 7,
        storeName: 'Mercado',
        purchaseDate: '2026-01-15',
        total: 12.5,
        currency: 'PEN',
        createdAt: '2026-01-15T20:00:00Z'
      },
      errors: {}
    });
    http.expectOne('http://localhost:8080/api/v1/receipts/7/products').flush({
      status: 200,
      message: 'Products retrieved',
      data: []
    });
    fixture.detectChanges();

    const content = fixture.nativeElement.textContent as string;
    expect(content).not.toContain('RUC comercial');
    expect(content).not.toContain('IGV / impuestos');
    expect(content).not.toContain('Observaciones');
  });
});
