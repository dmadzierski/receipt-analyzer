import {Component, Inject} from '@angular/core';
import {DatePipe, DecimalPipe} from '@angular/common';
import {MatButtonModule} from '@angular/material/button';
import {MAT_DIALOG_DATA, MatDialogModule} from '@angular/material/dialog';
import {MatListModule} from '@angular/material/list';
import {WalletReceipt} from '../../model/wallet.model';

export interface AttachReceiptDialogData {
  receipts: WalletReceipt[];
}

@Component({
  selector: 'app-attach-receipt-dialog',
  standalone: true,
  imports: [MatDialogModule, MatButtonModule, MatListModule, DatePipe, DecimalPipe],
  templateUrl: './attach-receipt-dialog.component.html',
})
export class AttachReceiptDialogComponent {
  constructor(@Inject(MAT_DIALOG_DATA) protected readonly data: AttachReceiptDialogData) {
  }
}
