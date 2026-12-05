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
}

export interface Debt {
  id: string;
  version: number;
  transactionId: string;
  transactionDate: string | null;
  counterparty: string | null;
  description: string | null;
  transactionAmount: number | null;
  amount: number;
  returnedAmount: number;
  remaining: number;
}

export interface TransactionDebt {
  personName: string;
  amount: number;
}

export interface NewDebt {
  personId: string;
  amount: number;
}
