import {StoreDetails} from './receipt.model';

export interface GetWalletListResponse {
  items: GetWalletListResponseItem[];
}

export interface GetWalletListResponseItem {
  id: string;
  name: string;
  balance: number;
}

export class AddWalletData {
  constructor(
    public name: string,
  ) {
  }
}

export interface AddWalletResponse {
  id: string;
}

export interface WalletDetails {
  id: string;
  version: number;
  name: string;
  balance: number;
}

export interface UpdateWalletBalanceResponse {
  id: string;
}

export interface WalletReceiptsResponse {
  receipts: WalletReceipt[];
}

export interface WalletReceipt {
  id: string;
  name: string;
  paymentDate?: string;
  isCorrect?: boolean;
  totalPrice?: number;
  createdDate: string;
  store?: StoreDetails;
}
