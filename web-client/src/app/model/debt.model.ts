export interface PersonListResponse {
  items: Person[];
}

export interface Person {
  id: string;
  name: string;
}

export interface CreatePersonResponse {
  id: string;
}

export interface DebtListResponse {
  totalAmount: number;
  totalReturned: number;
  totalRemaining: number;
  persons: PersonDebts[];
}

export interface PersonDebts {
  id: string;
  name: string;
  amount: number;
  returned: number;
  remaining: number;
  debts: Debt[];
  repayments: Repayment[];
}

export interface Debt {
  id: string;
  version: number;
  walletId: string;
  transactionId: string;
  transactionDate: string | null;
  counterparty: string | null;
  description: string | null;
  transactionAmount: number | null;
  amount: number;
  returned: number;
  remaining: number;
}

export type RepaymentKind = 'CASH' | 'TRANSFER' | 'PURCHASE' | 'OTHER';

export const REPAYMENT_KIND_LABELS: Record<RepaymentKind, string> = {
  CASH: 'Cash',
  TRANSFER: 'Bank transfer',
  PURCHASE: 'Bought something for me',
  OTHER: 'Other',
};

export interface Repayment {
  id: string;
  walletId: string;
  date: string;
  amount: number;
  kind: RepaymentKind;
  description: string | null;
  categoryId: string | null;
  transactionId: string | null;
  allocations: RepaymentAllocation[];
}

export interface RepaymentAllocation {
  debtId: string;
  amount: number;
}

export interface NewRepayment {
  walletId: string;
  personId: string;
  date: string;
  amount: number;
  kind: RepaymentKind;
  description: string | null;
  categoryId: string | null;
  transactionId: string | null;
  allocations: RepaymentAllocation[];
}

export interface IncomingTransactionsResponse {
  transactions: IncomingTransaction[];
}

export interface IncomingTransaction {
  id: string;
  transactionDate: string;
  counterparty: string | null;
  description: string | null;
  amount: number;
}

export interface TransactionDebt {
  personName: string;
  amount: number;
}

export interface NewDebt {
  personId: string;
  amount: number;
}
