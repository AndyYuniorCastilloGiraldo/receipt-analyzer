import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ReceiptApiService } from '../../core/services/receipt-api.service';
import { ProductCategory, ReceiptStatistics } from '../../shared/models/receipt.model';
import { httpErrorMessage } from '../../shared/utils/http-error-message';
import { AppIconComponent } from '../../shared/components/app-icon.component';
import { RevealDirective } from '../../shared/directives/reveal.directive';

@Component({
  selector: 'app-statistics',
  standalone: true,
  imports: [CurrencyPipe, FormsModule, AppIconComponent, RevealDirective],
  templateUrl: './statistics.component.html',
  styleUrl: './statistics.component.scss'
})
export class StatisticsComponent implements OnInit {
  private readonly receiptsApi = inject(ReceiptApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);

  protected statistics?: ReceiptStatistics;
  protected fromDate = '';
  protected toDate = '';
  protected loading = false;
  protected errorMessage = '';
  protected activeChartTab: 'month' | 'store' | 'category' = 'month';

  protected get activeChartIndex(): number {
    return this.activeChartTab === 'month' ? 0 : this.activeChartTab === 'store' ? 1 : 2;
  }

  protected get categoryEntries(): ProductCategory[] {
    return this.statistics?.productsByCategory ?? [];
  }

  protected get maxCategoryQuantity(): number {
    return Math.max(...this.categoryEntries.map((entry) => entry.totalQuantity), 0);
  }

  protected onChartTabKeydown(event: KeyboardEvent, current: 'month' | 'store' | 'category'): void {
    const tabs = ['month', 'store', 'category'] as const;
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
    this.activeChartTab = tabs[nextIndex];
    (event.currentTarget as HTMLElement).parentElement
      ?.querySelector<HTMLButtonElement>(`[data-tab="${tabs[nextIndex]}"]`)
      ?.focus();
  }

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    if (this.loading) {
      return;
    }
    if (this.fromDate && this.toDate && this.fromDate > this.toDate) {
      this.errorMessage = 'La fecha inicial debe ser anterior o igual a la fecha final.';
      return;
    }

    this.loading = true;
    this.errorMessage = '';
    this.receiptsApi.statistics(this.fromDate || undefined, this.toDate || undefined).subscribe({
      next: (response) => {
        this.statistics = response.data;
        this.changeDetector.markForCheck();
      },
      error: (error: unknown) => {
        this.errorMessage = httpErrorMessage(error, 'No pudimos cargar las estadísticas.');
        this.loading = false;
        this.changeDetector.markForCheck();
      },
      complete: () => {
        this.loading = false;
        this.changeDetector.markForCheck();
      }
    });
  }

  protected retry(): void {
    this.load();
  }

  protected monthlyWidth(total: number, currency: string): number {
    const values = (this.statistics?.expensesByMonth ?? [])
      .filter((entry) => entry.currency === currency)
      .map((entry) => entry.total);
    const max = Math.max(...values, 0);
    return max ? (total / max) * 100 : 0;
  }

  protected storeWidth(total: number, currency: string): number {
    const values = (this.statistics?.expensesByStore ?? [])
      .filter((entry) => entry.currency === currency)
      .map((entry) => entry.total);
    const max = Math.max(...values, 0);
    return max ? (total / max) * 100 : 0;
  }

  protected categoryWidth(quantity: number): number {
    return this.maxCategoryQuantity ? (quantity / this.maxCategoryQuantity) * 100 : 0;
  }
}
