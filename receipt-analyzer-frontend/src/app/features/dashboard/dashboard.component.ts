import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ReceiptApiService } from '../../core/services/receipt-api.service';
import { Receipt, ReceiptHistory, ReceiptStatistics } from '../../shared/models/receipt.model';
import { httpErrorMessage } from '../../shared/utils/http-error-message';
import { AppIconComponent } from '../../shared/components/app-icon.component';
import { RevealDirective } from '../../shared/directives/reveal.directive';
import { CountUpDirective } from '../../shared/directives/count-up.directive';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, RouterLink, AppIconComponent, RevealDirective, CountUpDirective],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss'
})
export class DashboardComponent implements OnInit {
  private readonly receiptsApi = inject(ReceiptApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);

  protected statistics?: ReceiptStatistics;
  protected recentReceipts: Receipt[] = [];
  protected loading = true;
  protected errorMessage = '';
  protected summaryLoaded = false;
  protected historyLoaded = false;

  ngOnInit(): void {
    this.receiptsApi.statistics().subscribe({
      next: (response) => {
        this.statistics = response.data;
        this.changeDetector.markForCheck();
      },
      error: (error: unknown) => {
        this.errorMessage = httpErrorMessage(error, 'No pudimos cargar tus estadísticas.');
        this.finishSummary();
      },
      complete: () => this.finishSummary()
    });
    this.receiptsApi.history({ page: 0, size: 5, direction: 'DESC' }).subscribe({
      next: (response) => {
        this.recentReceipts = response.data.content;
        this.changeDetector.markForCheck();
      },
      error: (error: unknown) => {
        this.errorMessage ||= httpErrorMessage(error, 'No pudimos cargar tus recibos recientes.');
        this.finishHistory();
      },
      complete: () => this.finishHistory()
    });
  }

  protected get receiptCount(): number {
    return this.statistics?.expensesByCurrency.reduce((count, row) => count + row.receiptCount, 0) ?? 0;
  }

  protected get averagesByCurrency(): Array<{ currency: string; average: number }> {
    return (this.statistics?.expensesByCurrency ?? []).map((row) => ({
      currency: row.currency,
      average: row.receiptCount ? row.total / row.receiptCount : 0
    }));
  }

  protected monthWidth(total: number, currency: string): number {
    const values = (this.statistics?.expensesByMonth ?? [])
      .filter((entry) => entry.currency === currency)
      .map((entry) => entry.total);
    const max = Math.max(...values, 0);
    return max ? (total / max) * 100 : 0;
  }

  private finishSummary(): void {
    this.summaryLoaded = true;
    this.updateLoading();
  }

  private finishHistory(): void {
    this.historyLoaded = true;
    this.updateLoading();
  }

  private updateLoading(): void {
    this.loading = !(this.summaryLoaded && this.historyLoaded);
    this.changeDetector.markForCheck();
  }
}
