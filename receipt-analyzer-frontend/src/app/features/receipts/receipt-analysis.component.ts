import { ChangeDetectorRef, Component, OnDestroy, inject } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { TimeoutError } from 'rxjs';
import { ReceiptApiService } from '../../core/services/receipt-api.service';
import { ReceiptWithProducts } from '../../shared/models/receipt.model';
import { httpErrorMessage } from '../../shared/utils/http-error-message';
import { AppIconComponent } from '../../shared/components/app-icon.component';
import { RevealDirective } from '../../shared/directives/reveal.directive';

const MAX_IMAGE_BYTES = 10 * 1024 * 1024;
const ACCEPTED_IMAGE_TYPES = new Set(['image/jpeg', 'image/png', 'image/webp']);

@Component({
  selector: 'app-receipt-analysis',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, RouterLink, AppIconComponent, RevealDirective],
  templateUrl: './receipt-analysis.component.html',
  styleUrl: './receipt-analysis.component.scss'
})
export class ReceiptAnalysisComponent implements OnDestroy {
  private readonly receiptsApi = inject(ReceiptApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);

  protected selectedFile?: File;
  protected previewUrl?: string;
  protected dragging = false;
  protected loading = false;
  protected errorMessage = '';
  protected result?: ReceiptWithProducts;

  ngOnDestroy(): void {
    this.revokePreview();
  }

  protected openFilePicker(input: HTMLInputElement): void {
    input.click();
  }

  protected onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.setFile(input.files?.[0]);
    input.value = '';
  }

  protected onDrop(event: DragEvent): void {
    event.preventDefault();
    this.dragging = false;
    this.setFile(event.dataTransfer?.files[0]);
  }

  protected onDragOver(event: DragEvent): void {
    event.preventDefault();
    this.dragging = true;
  }

  protected onDragLeave(): void {
    this.dragging = false;
  }

  protected removeFile(): void {
    this.selectedFile = undefined;
    this.result = undefined;
    this.revokePreview();
    this.errorMessage = '';
  }

  protected additionalDataEntries(data?: Record<string, string> | null): [string, string][] {
    return Object.entries(data ?? {});
  }

  protected analyze(): void {
    if (!this.selectedFile || this.loading) {
      return;
    }

    this.loading = true;
    this.errorMessage = '';
    this.result = undefined;
    this.receiptsApi.analyzeAndSave(this.selectedFile).subscribe({
      next: (response) => {
        this.result = response.data;
        this.changeDetector.markForCheck();
      },
      error: (error: unknown) => {
        this.errorMessage = this.analysisErrorMessage(error);
        this.loading = false;
        this.changeDetector.markForCheck();
      },
      complete: () => {
        this.loading = false;
        this.changeDetector.markForCheck();
      }
    });
  }

  private analysisErrorMessage(error: unknown): string {
    if (error instanceof TimeoutError) {
      return 'El análisis tardó demasiado y se canceló. Puedes volver a intentarlo.';
    }

    if (error instanceof HttpErrorResponse) {
      if (error.status === 503) {
        return httpErrorMessage(
          error,
          'Gemini está temporalmente saturado. Espera un momento y vuelve a intentarlo.'
        );
      }
      if (error.status === 504) {
        return 'Gemini tardó demasiado en responder. Vuelve a intentarlo en unos momentos.';
      }
      if (error.status === 0) {
        return 'No se pudo conectar con el backend. Revisa tu conexión e inténtalo de nuevo.';
      }
    }

    if (error instanceof Error) {
      return error.message;
    }

    return httpErrorMessage(error, 'No pudimos analizar este recibo. Inténtalo otra vez.');
  }

  private setFile(file?: File): void {
    this.errorMessage = '';
    this.result = undefined;
    if (!file) {
      return;
    }
    this.selectedFile = undefined;
    this.revokePreview();
    if (!ACCEPTED_IMAGE_TYPES.has(file.type.toLowerCase())) {
      this.errorMessage = 'Formato no permitido. Selecciona una imagen JPEG, PNG o WebP.';
      return;
    }
    if (file.size === 0) {
      this.errorMessage = 'El archivo está vacío. Elige otra imagen.';
      return;
    }
    if (file.size > MAX_IMAGE_BYTES) {
      this.errorMessage = 'La imagen supera el límite de 10 MB.';
      return;
    }

    this.selectedFile = file;
    this.previewUrl = URL.createObjectURL(file);
  }

  private revokePreview(): void {
    if (this.previewUrl) {
      URL.revokeObjectURL(this.previewUrl);
      this.previewUrl = undefined;
    }
  }
}
