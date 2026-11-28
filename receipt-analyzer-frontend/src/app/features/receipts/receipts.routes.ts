import { Routes } from '@angular/router';
import { ReceiptAnalysisComponent } from './receipt-analysis.component';
import { ReceiptDetailComponent } from './receipt-detail.component';
import { ReceiptHistoryComponent } from './receipt-history.component';

export const RECEIPTS_ROUTES: Routes = [
  { path: '', component: ReceiptHistoryComponent },
  { path: 'analyze', component: ReceiptAnalysisComponent },
  { path: ':id', component: ReceiptDetailComponent }
];
