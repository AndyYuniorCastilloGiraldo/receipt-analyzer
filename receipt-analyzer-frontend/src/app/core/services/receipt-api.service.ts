import { Injectable, inject } from '@angular/core';
import { Observable, defer, from, of, switchMap, timeout } from 'rxjs';
import { ApiService } from './api.service';
import { ApiResponse } from '../../shared/models/api-response.model';
import {
  Receipt,
  ReceiptHistory,
  ReceiptProduct,
  ReceiptStatistics,
  ReceiptWithProducts
} from '../../shared/models/receipt.model';

export interface ReceiptHistoryQuery {
  page?: number;
  size?: number;
  direction?: 'ASC' | 'DESC';
  storeName?: string;
  fromDate?: string;
  toDate?: string;
}

const IMAGE_COMPRESSION_THRESHOLD_BYTES = 1024 * 1024;
const MAX_IMAGE_DIMENSION = 1600;
const JPEG_QUALITY = 0.86;
const ANALYSIS_TIMEOUT_MS = 35_000;

@Injectable({ providedIn: 'root' })
export class ReceiptApiService {
  private readonly api = inject(ApiService);

  history(query: ReceiptHistoryQuery = {}): Observable<ApiResponse<ReceiptHistory>> {
    return this.api.get<ApiResponse<ReceiptHistory>>('receipts/history', {
      page: query.page ?? 0,
      size: query.size ?? 20,
      direction: query.direction ?? 'DESC',
      storeName: query.storeName,
      fromDate: query.fromDate,
      toDate: query.toDate
    });
  }

  statistics(fromDate?: string, toDate?: string): Observable<ApiResponse<ReceiptStatistics>> {
    return this.api.get<ApiResponse<ReceiptStatistics>>('receipts/statistics', {
      fromDate,
      toDate
    });
  }

  receipt(id: number): Observable<ApiResponse<Receipt>> {
    return this.api.get<ApiResponse<Receipt>>(`receipts/${id}`);
  }

  products(receiptId: number): Observable<ApiResponse<ReceiptProduct[]>> {
    return this.api.get<ApiResponse<ReceiptProduct[]>>(`receipts/${receiptId}/products`);
  }

  analyzeAndSave(image: File): Observable<ApiResponse<ReceiptWithProducts>> {
    return defer(() => image.size <= IMAGE_COMPRESSION_THRESHOLD_BYTES
      ? of(image)
      : from(this.compressImage(image))
    ).pipe(
      switchMap((uploadImage) => {
        const formData = new FormData();
        formData.append('image', uploadImage);
        return this.api.post<ApiResponse<ReceiptWithProducts>>(
          'ai/receipt-analysis/upload',
          formData
        ).pipe(timeout({ first: ANALYSIS_TIMEOUT_MS }));
      })
    );
  }

  private async compressImage(image: File): Promise<File> {
    const bitmap = await createImageBitmap(image);
    try {
      const scale = Math.min(
        1,
        MAX_IMAGE_DIMENSION / Math.max(bitmap.width, bitmap.height)
      );
      const canvas = document.createElement('canvas');
      canvas.width = Math.max(1, Math.round(bitmap.width * scale));
      canvas.height = Math.max(1, Math.round(bitmap.height * scale));

      const context = canvas.getContext('2d');
      if (!context) {
        throw new Error('No se pudo preparar la imagen para el análisis.');
      }

      context.fillStyle = getComputedStyle(document.documentElement)
        .getPropertyValue('--receipt-paper')
        .trim() || 'white';
      context.fillRect(0, 0, canvas.width, canvas.height);
      context.drawImage(bitmap, 0, 0, canvas.width, canvas.height);

      const compressed = await new Promise<Blob>((resolve, reject) => {
        canvas.toBlob(
          (blob) => blob
            ? resolve(blob)
            : reject(new Error('No se pudo comprimir la imagen para el análisis.')),
          'image/jpeg',
          JPEG_QUALITY
        );
      });

      const fileName = image.name.replace(/\.[^.]+$/, '') || 'receipt';
      return new File([compressed], `${fileName}.jpg`, {
        type: 'image/jpeg',
        lastModified: image.lastModified
      });
    } finally {
      bitmap.close();
    }
  }
}
