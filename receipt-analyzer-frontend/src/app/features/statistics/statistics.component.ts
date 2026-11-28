import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ReceiptApiService } from '../../core/services/receipt-api.service';
import { ReceiptStatistics } from '../../shared/models/receipt.model';
import { httpErrorMessage } from '../../shared/utils/http-error-message';

@Component({
  selector: 'app-statistics',
  standalone: true,
  imports: [CurrencyPipe, FormsModule],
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
    const max = Math.max(...(this.statistics?.productsByCategory ?? []).map((entry) => entry.totalQuantity), 0);
    return max ? (quantity / max) * 100 : 0;
  }
}
