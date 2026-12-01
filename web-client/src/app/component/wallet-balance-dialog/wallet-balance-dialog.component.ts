import {Component, inject} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {MatButtonModule} from '@angular/material/button';
import {MAT_DIALOG_DATA, MatDialogModule, MatDialogRef} from '@angular/material/dialog';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';

export interface WalletBalanceDialogData {
  balance: number;
}

@Component({
  selector: 'app-wallet-balance-dialog',
  imports: [FormsModule, MatButtonModule, MatDialogModule, MatFormFieldModule, MatInputModule],
  templateUrl: './wallet-balance-dialog.component.html',
})
export class WalletBalanceDialogComponent {
  private readonly dialogRef = inject(MatDialogRef<WalletBalanceDialogComponent, number>);
  balance: number | null = inject<WalletBalanceDialogData>(MAT_DIALOG_DATA).balance;

  save() {
    if (this.balance === null) return;
    this.dialogRef.close(this.balance);
  }
}
