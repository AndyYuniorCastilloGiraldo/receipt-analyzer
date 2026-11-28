export interface Receipt {
  id: number;
  storeName: string;
  purchaseDate: string;
  total: number;
  currency: string;
  createdAt: string;
  merchantTaxId?: string | null;
  merchantAddress?: string | null;
  purchaseTime?: string | null;
  receiptNumber?: string | null;
  receiptType?: string | null;
  subtotal?: number | null;
  taxAmount?: number | null;
  discounts?: number | null;
  tip?: number | null;
  paymentMethod?: string | null;
  observations?: string | null;
  additionalData?: Record<string, string> | null;
}

export interface ReceiptHistory {
  content: Receipt[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface ReceiptProduct {
  id: number;
  name: string;
  quantity: number;
  unitPrice: number;
  subtotal: number;
  unit?: string | null;
  discount?: number | null;
  taxAmount?: number | null;
  category?: string | null;
  additionalData?: Record<string, string> | null;
}

export interface ReceiptWithProducts {
  message: string;
  receiptId: number;
  receipt: Receipt;
  products: ReceiptProduct[];
}

export interface ReceiptStatistics {
  expensesByCurrency: CurrencyExpense[];
  expensesByMonth: MonthlyExpense[];
  expensesByStore: StoreExpense[];
  mostPurchasedProducts: TopProduct[];
  expensesComponentsByCurrency?: ExpenseComponents[];
  productsByCategory?: ProductCategory[];
}

export interface CurrencyExpense {
  currency: string;
  total: number;
  receiptCount: number;
}

export interface MonthlyExpense {
  month: string;
  currency: string;
  total: number;
  receiptCount: number;
}

export interface StoreExpense {
  storeName: string;
  currency: string;
  total: number;
  receiptCount: number;
}

export interface TopProduct {
  name: string;
  totalQuantity: number;
  receiptCount: number;
}

export interface ExpenseComponents {
  currency: string;
  subtotal?: number | null;
  taxAmount?: number | null;
  discounts?: number | null;
  tip?: number | null;
}

export interface ProductCategory {
  category: string;
  totalQuantity: number;
  productCount: number;
}
