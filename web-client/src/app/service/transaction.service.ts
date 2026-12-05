import {HttpClient} from '@angular/common/http';
import {inject, Injectable} from '@angular/core';
import {Observable} from 'rxjs';
import {
  BankStatementFormat,
  BankStatementFormatsResponse,
  ImportTransactionsResponse,
  UpdateTransactionResponse,
  WalletTransactionsResponse,
} from '../model/transaction.model';

@Injectable({
  providedIn: 'root',
})
export class TransactionService {
  private readonly httpClient = inject(HttpClient);

  getFormats(): Observable<BankStatementFormatsResponse> {
    return this.httpClient.get<BankStatementFormatsResponse>('/api/transactions/formats');
  }

  getWalletTransactions(walletId: string, month: string): Observable<WalletTransactionsResponse> {
    return this.httpClient.get<WalletTransactionsResponse>('/api/transactions', {params: {walletId, month}});
  }

  importTransactions(walletId: string, file: File, format: BankStatementFormat): Observable<ImportTransactionsResponse> {
    const body = new FormData();
    body.append('file', file, file.name);
    return this.httpClient.post<ImportTransactionsResponse>(
      `/api/wallets/${walletId}/transactions/import`,
      body,
      {params: {format}}
    );
  }

  attachReceipt(transactionId: string, receiptId: string, version: number): Observable<UpdateTransactionResponse> {
    return this.httpClient.put<UpdateTransactionResponse>(`/api/transactions/${transactionId}/receipt`, {receiptId, version});
  }

  detachReceipt(transactionId: string, version: number): Observable<UpdateTransactionResponse> {
    return this.httpClient.delete<UpdateTransactionResponse>(`/api/transactions/${transactionId}/receipt`, {
      params: {version},
    });
  }

  updateCategory(transactionId: string, categoryId: string | null, version: number): Observable<UpdateTransactionResponse> {
    return this.httpClient.put<UpdateTransactionResponse>(`/api/transactions/${transactionId}/category`, {categoryId, version});
  }

  markTransfer(transactionId: string, walletId: string, version: number): Observable<UpdateTransactionResponse> {
    return this.httpClient.put<UpdateTransactionResponse>(`/api/transactions/${transactionId}/transfer`, {walletId, version});
  }

  unmarkTransfer(transactionId: string, version: number): Observable<UpdateTransactionResponse> {
    return this.httpClient.delete<UpdateTransactionResponse>(`/api/transactions/${transactionId}/transfer`, {params: {version}});
  }

  deleteTransaction(transactionId: string): Observable<void> {
    return this.httpClient.delete<void>(`/api/transactions/${transactionId}`);
  }
}
