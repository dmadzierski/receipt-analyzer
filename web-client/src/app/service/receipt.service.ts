import {HttpClient} from '@angular/common/http';
import {inject, Injectable} from '@angular/core';
import {Observable} from 'rxjs';
import {
  CreateReceiptData,
  CreateReceiptResponse,
  CreateRevisionRequest, CreateRevisionResponse,
  GetReceiptDetailsResponse,
  Revision,
  UpdateReceiptRequest,
  UpdateReceiptResponse,
} from '../model/receipt.model';
import {WalletReceiptsResponse} from '../model/wallet.model';

@Injectable({
  providedIn: 'root',
})
export class ReceiptService {
  private readonly httpClient = inject(HttpClient);

  getWalletReceipts(walletId: string, month: string): Observable<WalletReceiptsResponse> {
    return this.httpClient.get<WalletReceiptsResponse>(
      '/api/receipts',
      {
        params: {walletId, month},
      }
    );
  }

  getAttachableReceipts(walletId: string): Observable<WalletReceiptsResponse> {
    return this.httpClient.get<WalletReceiptsResponse>('/api/receipts/attachable', {params: {walletId}});
  }

  getReceiptDetails(id: string): Observable<GetReceiptDetailsResponse> {
    return this.httpClient.get<GetReceiptDetailsResponse>(
      '/api/receipts/' + id,
      {
        withCredentials: true,
      }
    );
  }

  addReceipt(data: CreateReceiptData): Observable<CreateReceiptResponse> {
    let body = new FormData();

    for (const file of data.files) {
      body.append('file', file, file.name);
    }

    body.append(
      'body',
      new File(
        [
          JSON.stringify({
            name: data.name,
            description: data.description,
            strategy: data.strategy,
            walletId: data.walletId,
            storeId: data.storeId,
          }),
        ],
        'body.json',
        {type: 'application/json'}
      )
    );

    return this.httpClient.post<CreateReceiptResponse>('/api/receipts', body);
  }

  getReceiptRevisions(receiptId: string): Observable<Revision[]> {
    return this.httpClient.get<Revision[]>(`/api/receipts/${receiptId}/revisions`)
  }

  createRevision(receiptId: string, body :CreateRevisionRequest) {
    return this.httpClient.post<CreateRevisionResponse>(`/api/receipts/${receiptId}`, body);
  }

  updateReceipt(receiptId: string, body: UpdateReceiptRequest): Observable<UpdateReceiptResponse> {
    return this.httpClient.put<UpdateReceiptResponse>(`/api/receipts/${receiptId}`, body);
  }

  deleteReceipt(receiptId: string): Observable<void> {
    return this.httpClient.delete<void>(`/api/receipts/${receiptId}`);
  }
}
