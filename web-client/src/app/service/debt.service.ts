import {HttpClient} from '@angular/common/http';
import {inject, Injectable} from '@angular/core';
import {map, Observable} from 'rxjs';
import {
  CreatePersonResponse,
  DebtListResponse,
  IncomingTransactionsResponse,
  NewDebt,
  NewRepayment,
  PersonListResponse,
  TransactionDebt
} from '../model/debt.model';

@Injectable({
  providedIn: 'root',
})
export class DebtService {
  private readonly httpClient = inject(HttpClient);

  getPersons(): Observable<PersonListResponse> {
    return this.httpClient.get<PersonListResponse>('/api/persons');
  }

  createPerson(name: string): Observable<CreatePersonResponse> {
    return this.httpClient.post<CreatePersonResponse>('/api/persons', {name});
  }

  getDebts(walletIds: string[]): Observable<DebtListResponse> {
    return this.httpClient.get<DebtListResponse>('/api/debts', {params: {walletIds: walletIds.join(',')}});
  }

  getDebtsByTransaction(walletId: string): Observable<Map<string, TransactionDebt[]>> {
    return this.getDebts([walletId]).pipe(map(response => {
      const byTransaction = new Map<string, TransactionDebt[]>();
      response.persons.forEach(person => person.debts.forEach(debt => {
        const debts = byTransaction.get(debt.transactionId) ?? [];
        debts.push({personName: person.name, amount: debt.amount});
        byTransaction.set(debt.transactionId, debts);
      }));
      return byTransaction;
    }));
  }

  createDebts(transactionId: string, debts: NewDebt[]): Observable<{ ids: string[] }> {
    return this.httpClient.post<{ ids: string[] }>('/api/debts', {transactionId, debts});
  }

  updateDebt(debtId: string, amount: number, version: number): Observable<{ id: string }> {
    return this.httpClient.put<{ id: string }>(`/api/debts/${debtId}`, {amount, version});
  }

  deleteDebt(debtId: string): Observable<void> {
    return this.httpClient.delete<void>(`/api/debts/${debtId}`);
  }

  createRepayment(repayment: NewRepayment): Observable<{ id: string }> {
    return this.httpClient.post<{ id: string }>('/api/repayments', repayment);
  }

  deleteRepayment(repaymentId: string): Observable<void> {
    return this.httpClient.delete<void>(`/api/repayments/${repaymentId}`);
  }

  getIncomingTransactions(walletId: string): Observable<IncomingTransactionsResponse> {
    return this.httpClient.get<IncomingTransactionsResponse>('/api/repayments/incoming-transactions', {params: {walletId}});
  }
}
