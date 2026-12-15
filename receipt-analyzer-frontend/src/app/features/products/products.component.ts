import { ChangeDetectorRef, Component, OnDestroy, OnInit, inject } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { ReceiptApiService } from '../../core/services/receipt-api.service';
import { Receipt, ReceiptProduct } from '../../shared/models/receipt.model';
import { httpErrorMessage } from '../../shared/utils/http-error-message';
import { AppIconComponent } from '../../shared/components/app-icon.component';
import { RevealDirective } from '../../shared/directives/reveal.directive';

@Component({
  selector: 'app-products',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, FormsModule, RouterLink, AppIconComponent, RevealDirective],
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
  protected activeTab: 'products' | 'categories' = 'products';
  private productsRequest?: Subscription;
  private requestedReceiptId: string | null = null;

  protected additionalDataEntries(data?: Record<string, string> | null): [string, string][] {
    return Object.entries(data ?? {});
  }

  ngOnDestroy(): void {
    this.productsRequest?.unsubscribe();
  }

  ngOnInit(): void {
    this.requestedReceiptId = this.route.snapshot.queryParamMap.get('receiptId');
    this.loadReceipts();
  }

  protected retryReceipts(): void {
    this.loadReceipts();
  }

  private loadReceipts(): void {
    this.loadingReceipts = true;
    this.errorMessage = '';
    this.receiptsApi.history({ page: 0, size: 100, direction: 'DESC' }).subscribe({
      next: (response) => {
        this.receipts = response.data.content;
        if (this.requestedReceiptId && this.receipts.some((receipt) => receipt.id === Number(this.requestedReceiptId))) {
          this.selectedReceiptId = this.requestedReceiptId;
          this.loadProducts(Number(this.requestedReceiptId));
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

  protected onTabKeydown(event: KeyboardEvent, current: 'products' | 'categories'): void {
    const tabs = ['products', 'categories'] as const;
    const index = tabs.indexOf(current);
    const nextIndex = event.key === 'ArrowRight'
      ? (index + 1) % tabs.length
      : event.key === 'ArrowLeft'
        ? (index - 1 + tabs.length) % tabs.length
        : event.key === 'Home'
          ? 0
          : event.key === 'End'
            ? tabs.length - 1
            : -1;
    if (nextIndex < 0) {
      return;
    }

    event.preventDefault();
    this.activeTab = tabs[nextIndex];
    (event.currentTarget as HTMLElement).parentElement
      ?.querySelector<HTMLButtonElement>(`[data-tab="${tabs[nextIndex]}"]`)
      ?.focus();
  }

  protected get selectedReceipt(): Receipt | undefined {
    return this.receipts.find((receipt) => receipt.id === Number(this.selectedReceiptId));
  }

  protected get categoryBreakdown(): Array<{ name: string; quantity: number; products: number }> {
    const categories = new Map<string, { name: string; quantity: number; products: number }>();
    for (const product of this.products) {
      const name = product.category?.trim() || 'Sin categoría';
      const entry = categories.get(name) ?? { name, quantity: 0, products: 0 };
      entry.quantity += product.quantity;
      entry.products += 1;
      categories.set(name, entry);
    }
    return [...categories.values()].sort((first, second) => second.quantity - first.quantity);
  }

  protected categoryWidth(quantity: number): number {
    const maximum = Math.max(...this.categoryBreakdown.map((category) => category.quantity), 0);
    return maximum ? (quantity / maximum) * 100 : 0;
  }

  protected retryProducts(): void {
    const receiptId = Number(this.selectedReceiptId);
    if (Number.isSafeInteger(receiptId) && receiptId > 0) {
      this.errorMessage = '';
      this.loadProducts(receiptId);
    }
  }

  private loadProducts(receiptId: number): void {
    this.productsRequest?.unsubscribe();
    this.loadingProducts = true;
    this.errorMessage = '';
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
