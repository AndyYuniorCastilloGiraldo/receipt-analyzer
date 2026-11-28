import { ChangeDetectorRef, Component, OnDestroy, OnInit, inject } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin, Subscription } from 'rxjs';
import { ReceiptApiService } from '../../core/services/receipt-api.service';
import { Receipt, ReceiptProduct } from '../../shared/models/receipt.model';
import { httpErrorMessage } from '../../shared/utils/http-error-message';

@Component({
  selector: 'app-receipt-detail',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, RouterLink],
  templateUrl: './receipt-detail.component.html',
  styleUrl: './receipt-detail.component.scss'
})
export class ReceiptDetailComponent implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly receiptsApi = inject(ReceiptApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);

  protected receipt?: Receipt;
  protected products: ReceiptProduct[] = [];
  protected loading = true;
  protected errorMessage = '';
  private receiptRequest?: Subscription;

  protected additionalDataEntries(data?: Record<string, string> | null): [string, string][] {
    return Object.entries(data ?? {});
  }

  ngOnDestroy(): void {
    this.receiptRequest?.unsubscribe();
  }

  ngOnInit(): void {
    this.route.paramMap.subscribe((params) => {
      const id = Number(params.get('id'));
      if (!Number.isSafeInteger(id) || id <= 0) {
        this.errorMessage = 'El identificador del recibo no es válido.';
        this.loading = false;
        this.changeDetector.markForCheck();
        return;
      }
      this.load(id);
    });
  }

  private load(id: number): void {
    this.receiptRequest?.unsubscribe();
    this.loading = true;
    this.errorMessage = '';
    this.receiptRequest = forkJoin({
      receipt: this.receiptsApi.receipt(id),
      products: this.receiptsApi.products(id)
    }).subscribe({
      next: (response) => {
        this.receipt = response.receipt.data;
        this.products = response.products.data;
        this.changeDetector.markForCheck();
      },
      error: (error: unknown) => {
        this.errorMessage = httpErrorMessage(error, 'No pudimos cargar el recibo.');
        this.loading = false;
        this.changeDetector.markForCheck();
      },
      complete: () => {
        this.loading = false;
        this.changeDetector.markForCheck();
      }
    });
  }
}
