import {Component, inject} from '@angular/core';
import {DecimalPipe} from '@angular/common';
import {MatButtonModule} from '@angular/material/button';
import {MAT_DIALOG_DATA, MatDialogModule} from '@angular/material/dialog';
import {MatListModule} from '@angular/material/list';
import {GetWalletListResponseItem} from '../../model/wallet.model';
import {WalletTransaction} from '../../model/transaction.model';

export interface TransferDialogData {
  transaction: WalletTransaction;
  wallets: GetWalletListResponseItem[];
}

@Component({
  selector: 'app-transfer-dialog',
  imports: [DecimalPipe, MatButtonModule, MatDialogModule, MatListModule],
  templateUrl: './transfer-dialog.component.html',
})
export class TransferDialogComponent {
  readonly data = inject<TransferDialogData>(MAT_DIALOG_DATA);
}
