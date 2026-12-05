export type BankStatementFormat = 'ALIOR_CSV';

export const BANK_STATEMENT_FORMAT_LABELS: Record<BankStatementFormat, string> = {
  ALIOR_CSV: 'Alior Bank (CSV)',
};

export interface BankStatementFormatsResponse {
  formats: BankStatementFormat[];
}

export interface WalletTransactionsResponse {
  transactions: WalletTransaction[];
}

export interface WalletTransaction {
  id: string;
  version: number;
  transactionDate: string;
  bookingDate?: string;
  amount: number;
  senderName?: string;
  senderAccount?: string;
  recipientName?: string;
  recipientAccount?: string;
  description?: string;
  receiptId?: string;
  receiptName?: string | null;
  categoryId?: string | null;
  transferTransactionId?: string | null;
  transferWalletId?: string | null;
  receiptCategories: ReceiptCategoryAmount[];
}

export interface ReceiptCategoryAmount {
  categoryId?: string | null;
  amount: number;
}

export interface ImportTransactionsResponse {
  imported: number;
  skipped: number;
}

export interface UpdateTransactionResponse {
  id: string;
}
