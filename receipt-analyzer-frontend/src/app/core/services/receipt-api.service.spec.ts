import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TimeoutError } from 'rxjs';
import { vi } from 'vitest';
import { ReceiptApiService } from './receipt-api.service';

describe('ReceiptApiService', () => {
  let service: ReceiptApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(ReceiptApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('sends history filters and paging as the backend query parameters', () => {
    service.history({
      page: 2,
      size: 10,
      direction: 'ASC',
      storeName: 'Market',
      fromDate: '2026-01-01',
      toDate: '2026-01-31'
    }).subscribe();

    const request = http.expectOne((req) => req.url === 'http://localhost:8080/api/v1/receipts/history');
    expect(request.request.method).toBe('GET');
    expect(request.request.params.get('page')).toBe('2');
    expect(request.request.params.get('size')).toBe('10');
    expect(request.request.params.get('direction')).toBe('ASC');
    expect(request.request.params.get('storeName')).toBe('Market');
    expect(request.request.params.get('fromDate')).toBe('2026-01-01');
    expect(request.request.params.get('toDate')).toBe('2026-01-31');
    request.flush({ data: { content: [], page: 2, size: 10, totalElements: 0, totalPages: 0, first: false, last: true } });
  });

  it('submits multipart image data using the backend image field', () => {
    const image = new File(['receipt image bytes'], 'receipt.png', { type: 'image/png' });
    service.analyzeAndSave(image).subscribe();

    const request = http.expectOne('http://localhost:8080/api/v1/ai/receipt-analysis/upload');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toBeInstanceOf(FormData);
    expect((request.request.body as FormData).get('image')).toBe(image);
    expect(request.request.headers.has('Content-Type')).toBe(false);
    request.flush({ data: { message: 'saved', receiptId: 7, receipt: {}, products: [] } });
  });

  it('compresses images over 1 MB to resized JPEG before uploading', async () => {
    const canvasContext = {
      fillStyle: '',
      fillRect: vi.fn(),
      drawImage: vi.fn()
    } as unknown as CanvasRenderingContext2D;
    vi.stubGlobal('createImageBitmap', vi.fn().mockResolvedValue({
      width: 2400,
      height: 1200,
      close: vi.fn()
    }));
    const getContext = vi.spyOn(HTMLCanvasElement.prototype, 'getContext')
      .mockReturnValue(canvasContext);
    const originalToBlob = Object.getOwnPropertyDescriptor(HTMLCanvasElement.prototype, 'toBlob');
    Object.defineProperty(HTMLCanvasElement.prototype, 'toBlob', {
      configurable: true,
      value: (callback: BlobCallback) => callback(new Blob(['compressed'], { type: 'image/jpeg' }))
    });

    try {
      const image = new File([new Uint8Array(1_100_000)], 'receipt.png', {
        type: 'image/png'
      });
      service.analyzeAndSave(image).subscribe();

      await vi.waitFor(() => {
        expect(canvasContext.drawImage).toHaveBeenCalled();
      });
      const request = http.expectOne('http://localhost:8080/api/v1/ai/receipt-analysis/upload');
      const uploaded = (request.request.body as FormData).get('image') as File;
      expect(uploaded.type).toBe('image/jpeg');
      expect(uploaded.name).toBe('receipt.jpg');
      expect(canvasContext.drawImage).toHaveBeenCalled();
      expect(getContext).toHaveBeenCalledWith('2d');
      request.flush({ data: { message: 'saved', receiptId: 7, receipt: {}, products: [] } });
    } finally {
      getContext.mockRestore();
      if (originalToBlob) {
        Object.defineProperty(HTMLCanvasElement.prototype, 'toBlob', originalToBlob);
      } else {
        Reflect.deleteProperty(HTMLCanvasElement.prototype, 'toBlob');
      }
      vi.unstubAllGlobals();
    }
  });

  it('ends the upload request after the configured response timeout', async () => {
    vi.useFakeTimers();
    let receivedError: unknown;
    const image = new File(['receipt image bytes'], 'receipt.png', { type: 'image/png' });
    service.analyzeAndSave(image).subscribe({
      error: (error: unknown) => {
        receivedError = error;
      }
    });
    const request = http.expectOne('http://localhost:8080/api/v1/ai/receipt-analysis/upload');

    await vi.advanceTimersByTimeAsync(35_000);

    expect(receivedError).toBeInstanceOf(TimeoutError);
    expect(request.cancelled).toBe(true);
    vi.useRealTimers();
  });
});
