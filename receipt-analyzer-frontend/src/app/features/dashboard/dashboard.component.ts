import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ReceiptApiService } from '../../core/services/receipt-api.service';
import { ProfileApiService } from '../../core/services/profile-api.service';
import { Receipt, ReceiptStatistics } from '../../shared/models/receipt.model';
import { httpErrorMessage } from '../../shared/utils/http-error-message';
import { AppIconComponent } from '../../shared/components/app-icon.component';
import { RevealDirective } from '../../shared/directives/reveal.directive';
import { CountUpDirective } from '../../shared/directives/count-up.directive';

interface SplinePoint {
  x: number;
  y: number;
  label: string;
  value: number;
}

interface CategoryItem {
  name: string;
  detail: string;
  valueLabel: string;
  percent: number;
}

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, RouterLink, AppIconComponent, RevealDirective, CountUpDirective],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss'
})
export class DashboardComponent implements OnInit {
  private readonly receiptsApi = inject(ReceiptApiService);
  private readonly profileApi = inject(ProfileApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);

  protected readonly ringCircumference = 2 * Math.PI * 44;

  protected userFirstName = '';
  protected statistics?: ReceiptStatistics;
  protected recentReceipts: Receipt[] = [];
  protected loading = true;
  protected errorMessage = '';
  protected summaryLoaded = false;
  protected historyLoaded = false;

  ngOnInit(): void {
    this.profileApi.currentUser().subscribe({
      next: (response) => {
        const fullName = response.data?.fullName?.trim() ?? '';
        this.userFirstName = fullName ? fullName.split(/\s+/)[0] : '';
        this.changeDetector.markForCheck();
      },
      error: () => {
        this.userFirstName = '';
      }
    });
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

  protected get productCount(): number {
    const byCategory = this.statistics?.productsByCategory;
    if (byCategory?.length) {
      return byCategory.reduce((sum, item) => sum + item.productCount, 0);
    }
    const topProducts = this.statistics?.mostPurchasedProducts ?? [];
    return topProducts.length;
  }

  protected get averagesByCurrency(): Array<{ currency: string; average: number }> {
    return (this.statistics?.expensesByCurrency ?? []).map((row) => ({
      currency: row.currency,
      average: row.receiptCount ? row.total / row.receiptCount : 0
    }));
  }

  protected get primaryExpense() {
    return this.statistics?.expensesByCurrency[0];
  }

  protected get primaryAverage() {
    return this.averagesByCurrency[0];
  }

  protected get splinePoints(): SplinePoint[] {
    const months = this.statistics?.expensesByMonth ?? [];
    const series = months.length
      ? months.slice(-6).map((item) => ({ label: item.month, value: item.total }))
      : [
          { label: 'S1', value: 18 },
          { label: 'S2', value: 32 },
          { label: 'S3', value: 26 },
          { label: 'S4', value: 44 },
          { label: 'S5', value: 38 },
          { label: 'S6', value: 52 }
        ];

    const values = series.map((item) => item.value);
    const min = Math.min(...values);
    const max = Math.max(...values);
    const range = max - min || 1;
    const width = 260;
    const height = 84;
    const padX = 10;
    const padY = 12;

    return series.map((item, idx) => {
      const x = series.length === 1
        ? width / 2
        : padX + (idx / (series.length - 1)) * (width - padX * 2);
      const normalized = (item.value - min) / range;
      const y = height - padY - normalized * (height - padY * 2);
      return { x: Math.round(x * 10) / 10, y: Math.round(y * 10) / 10, label: item.label, value: item.value };
    });
  }

  protected get splineLinePath(): string {
    const pts = this.splinePoints;
    if (!pts.length) return '';
    if (pts.length === 1) return `M ${pts[0].x} ${pts[0].y}`;
    let d = `M ${pts[0].x} ${pts[0].y}`;
    for (let i = 0; i < pts.length - 1; i++) {
      const p0 = pts[i];
      const p1 = pts[i + 1];
      const cx = (p0.x + p1.x) / 2;
      d += ` C ${cx} ${p0.y}, ${cx} ${p1.y}, ${p1.x} ${p1.y}`;
    }
    return d;
  }

  protected get splineAreaPath(): string {
    const pts = this.splinePoints;
    if (!pts.length) return '';
    const line = this.splineLinePath;
    const last = pts[pts.length - 1];
    const first = pts[0];
    return `${line} L ${last.x} 92 L ${first.x} 92 Z`;
  }

  protected get variationLabel(): string {
    const months = this.statistics?.expensesByMonth ?? [];
    if (months.length < 2) {
      return months.length === 1 ? 'Mes actual' : 'Sin variación';
    }
    const prev = months[months.length - 2].total;
    const curr = months[months.length - 1].total;
    if (!prev) return 'Nuevo período';
    const pct = ((curr - prev) / prev) * 100;
    const sign = pct >= 0 ? '+' : '';
    return `${sign}${pct.toFixed(1)}%`;
  }

  protected get budgetPercent(): number {
    const total = this.primaryExpense?.total ?? 0;
    if (!total) return 0;
    const referenceCap = Math.max(total * 1.35, 1000);
    return Math.min(100, Math.round((total / referenceCap) * 100));
  }

  protected get ringDashOffset(): number {
    return this.ringCircumference * (1 - this.budgetPercent / 100);
  }

  protected get topCategories(): CategoryItem[] {
    const categories = this.statistics?.productsByCategory ?? [];
    if (categories.length) {
      const maxQty = Math.max(...categories.map((c) => c.totalQuantity), 1);
      return categories.slice(0, 5).map((category) => ({
        name: category.category,
        detail: `${category.productCount} productos`,
        valueLabel: `${category.totalQuantity} uds`,
        percent: Math.round((category.totalQuantity / maxQty) * 100)
      }));
    }

    const stores = this.statistics?.expensesByStore ?? [];
    if (stores.length) {
      const maxTotal = Math.max(...stores.map((s) => s.total), 1);
      return stores.slice(0, 5).map((store) => ({
        name: store.storeName,
        detail: `${store.receiptCount} recibos`,
        valueLabel: new Intl.NumberFormat('es-PE', {
          style: 'currency',
          currency: store.currency || 'PEN',
          minimumFractionDigits: 2
        }).format(store.total),
        percent: Math.round((store.total / maxTotal) * 100)
      }));
    }

    return [];
  }

  protected monthWidth(total: number, currency: string): number {
    const values = (this.statistics?.expensesByMonth ?? [])
      .filter((entry) => entry.currency === currency)
      .map((entry) => entry.total);
    const max = Math.max(...values, 0);
    return max ? (total / max) * 100 : 0;
  }

  protected downloadReport(): void {
    const rows: string[] = ['Seccion,Detalle,Moneda,Monto_o_Cantidad'];
    for (const exp of this.statistics?.expensesByCurrency ?? []) {
      rows.push(`Resumen,"${exp.receiptCount} recibos",${exp.currency},${exp.total}`);
    }
    for (const month of this.statistics?.expensesByMonth ?? []) {
      rows.push(`Mensual,"${month.month}",${month.currency},${month.total}`);
    }
    for (const receipt of this.recentReceipts) {
      rows.push(`Recibo,"${receipt.storeName.replace(/"/g, '""')} (${receipt.purchaseDate})",${receipt.currency},${receipt.total}`);
    }
    const blob = new Blob([rows.join('\n')], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = 'receiptly-reporte.csv';
    link.click();
    URL.revokeObjectURL(url);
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
