import { ChangeDetectorRef, Component, OnDestroy, OnInit, inject } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { ReceiptApiService } from '../../core/services/receipt-api.service';
import { Receipt, ReceiptProduct } from '../../shared/models/receipt.model';
import { httpErrorMessage } from '../../shared/utils/http-error-message';

@Component({
  selector: 'app-products',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, FormsModule, RouterLink],
  templateUrl: './products.component.html',
  styleUrl: './products.component.scss'
})
export class ProductsComponent implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly receiptsApi = inject(ReceiptApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);

  protected receipts: Receipt[] = [];
  protected selectedReceiptId = '';
  protected products: ReceiptProduct[] = [];
  protected loadingReceipts = true;
  protected loadingProducts = false;
  protected errorMessage = '';
  private productsRequest?: Subscription;

  protected additionalDataEntries(data?: Record<string, string> | null): [string, string][] {
    return Object.entries(data ?? {});
  }

  ngOnDestroy(): void {
    this.productsRequest?.unsubscribe();
  }

  ngOnInit(): void {
    const requestedId = this.route.snapshot.queryParamMap.get('receiptId');
    this.receiptsApi.history({ page: 0, size: 100, direction: 'DESC' }).subscribe({
      next: (response) => {
        this.receipts = response.data.content;
        if (requestedId && this.receipts.some((receipt) => receipt.id === Number(requestedId))) {
          this.selectedReceiptId = requestedId;
          this.loadProducts(Number(requestedId));
        }
        this.changeDetector.markForCheck();
      },
      error: (error: unknown) => {
        this.errorMessage = httpErrorMessage(error, 'No pudimos cargar tus recibos.');
        this.loadingReceipts = false;
        this.changeDetector.markForCheck();
      },
      complete: () => {
        this.loadingReceipts = false;
        this.changeDetector.markForCheck();
      }
    });
  }

  protected selectReceipt(id: string): void {
    this.selectedReceiptId = id;
    this.products = [];
    this.errorMessage = '';
    const receiptId = Number(id);
    if (Number.isSafeInteger(receiptId) && receiptId > 0) {
      this.loadProducts(receiptId);
    }
  }

  protected get selectedReceipt(): Receipt | undefined {
    return this.receipts.find((receipt) => receipt.id === Number(this.selectedReceiptId));
  }

  private loadProducts(receiptId: number): void {
    this.productsRequest?.unsubscribe();
    this.loadingProducts = true;
    this.productsRequest = this.receiptsApi.products(receiptId).subscribe({
      next: (response) => {
        this.products = response.data;
        this.changeDetector.markForCheck();
      },
      error: (error: unknown) => {
        this.errorMessage = httpErrorMessage(error, 'No pudimos cargar los productos de este recibo.');
        this.loadingProducts = false;
        this.changeDetector.markForCheck();
      },
      complete: () => {
        this.loadingProducts = false;
        this.changeDetector.markForCheck();
      }
    });
  }
}
