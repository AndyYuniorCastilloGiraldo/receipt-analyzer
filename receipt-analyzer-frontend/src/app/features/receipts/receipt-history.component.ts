import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { DatePipe, CurrencyPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ReceiptApiService } from '../../core/services/receipt-api.service';
import { ReceiptHistory } from '../../shared/models/receipt.model';
import { httpErrorMessage } from '../../shared/utils/http-error-message';
import { AppIconComponent } from '../../shared/components/app-icon.component';
import { RevealDirective } from '../../shared/directives/reveal.directive';

@Component({
  selector: 'app-receipt-history',
  standalone: true,
  imports: [DatePipe, CurrencyPipe, FormsModule, RouterLink, AppIconComponent, RevealDirective],
  templateUrl: './receipt-history.component.html',
  styleUrl: './receipt-history.component.scss'
})
export class ReceiptHistoryComponent implements OnInit {
  private readonly receiptsApi = inject(ReceiptApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);

  protected history?: ReceiptHistory;
  protected storeName = '';
  protected fromDate = '';
  protected toDate = '';
  protected direction: 'ASC' | 'DESC' = 'DESC';
  protected page = 0;
  protected loading = false;
  protected errorMessage = '';

  protected additionalDataEntries(data?: Record<string, string> | null): [string, string][] {
    return Object.entries(data ?? {});
  }

  ngOnInit(): void {
    this.load();
  }

  protected applyFilters(): void {
    this.page = 0;
    this.load();
  }

  protected changePage(page: number): void {
    if (page < 0 || (this.history && page >= this.history.totalPages)) {
      return;
    }
    this.page = page;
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
    this.receiptsApi.history({
      page: this.page,
      size: 10,
      direction: this.direction,
      storeName: this.storeName.trim() || undefined,
      fromDate: this.fromDate || undefined,
      toDate: this.toDate || undefined
    }).subscribe({
      next: (response) => {
        this.history = response.data;
        this.changeDetector.markForCheck();
      },
      error: (error: unknown) => {
        this.errorMessage = httpErrorMessage(error, 'No pudimos cargar el historial.');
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
