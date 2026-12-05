import {Component, OnInit} from '@angular/core';
import {ActivatedRoute, Router} from '@angular/router';
import {FormsModule} from '@angular/forms';
import {MatButtonModule} from '@angular/material/button';
import {MatDatepickerModule} from '@angular/material/datepicker';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatSelectModule} from '@angular/material/select';
import {MatTabsModule} from '@angular/material/tabs';
import {MatIconModule} from '@angular/material/icon';
import {MatDialog} from '@angular/material/dialog';
import {MatSnackBar} from '@angular/material/snack-bar';
import {provideNativeDateAdapter} from '@angular/material/core';
import {WalletDetails, WalletReceipt} from '../model/wallet.model';
import {BANK_STATEMENT_FORMAT_LABELS, BankStatementFormat, WalletTransaction} from '../model/transaction.model';
import {WalletService} from '../service/wallet-service';
import {ReceiptService} from '../service/receipt.service';
import {TransactionService} from '../service/transaction.service';
import {ReceiptListComponent} from '../component/receipt-list/receipt-list.component';
import {TransactionCategoryChange, TransactionListComponent} from '../component/transaction-list/transaction-list.component';
import {ProductCategoryService} from '../service/product-category.service';
import {ProductCategory} from '../model/product-category.model';
import {AttachReceiptDialogComponent} from '../component/attach-receipt-dialog/attach-receipt-dialog.component';
import {ConfirmDialogComponent} from '../component/confirm-dialog/confirm-dialog.component';
import {isVersionConflict} from '../error/version-conflict';
import {WalletBalanceDialogComponent} from '../component/wallet-balance-dialog/wallet-balance-dialog.component';
import {DecimalPipe} from '@angular/common';
import {DebtService} from '../service/debt.service';
import {TransactionDebt} from '../model/debt.model';
import {SplitDialogComponent} from '../component/split-dialog/split-dialog.component';
import {TransferDialogComponent} from '../component/transfer-dialog/transfer-dialog.component';


@Component({
  selector: 'app-wallet-details',
  imports: [
    DecimalPipe,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    FormsModule,
    MatDatepickerModule,
    MatButtonModule,
    MatTabsModule,
    MatIconModule,
    ReceiptListComponent,
    TransactionListComponent
  ],
  providers: [provideNativeDateAdapter()],
  templateUrl: './wallet-details.component.html',
  styleUrl: './wallet-details.component.scss',
})
export class WalletDetailsComponent implements OnInit {
  public wallet: WalletDetails = {
    id: '',
    version: 0,
    name: '',
    balance: 0
  };
  public editingName = false;
  public nameDraft = '';
  public receipts: WalletReceipt[] = [];
  public transactions: WalletTransaction[] = [];
  public debts = new Map<string, TransactionDebt[]>();
  public categories: ProductCategory[] = [];
  public importing = false;
  public formats: BankStatementFormat[] = [];
  public selectedFormat?: BankStatementFormat;
  public month = new Date(new Date().getFullYear(), new Date().getMonth(), 1);
  private walletId = '';

  constructor(
    private readonly walletService: WalletService,
    private readonly receiptService: ReceiptService,
    private readonly transactionService: TransactionService,
    private readonly productCategoryService: ProductCategoryService,
    private readonly debtService: DebtService,
    private readonly dialog: MatDialog,
    private readonly snackBar: MatSnackBar,
    private readonly route: ActivatedRoute,
    private readonly router: Router
  ) {
  }

  ngOnInit(): void {
    this.productCategoryService.getProductCategoryList().subscribe((res) => this.categories = res.items);
    this.transactionService.getFormats().subscribe((res) => {
      this.formats = res.formats;
      this.selectedFormat = res.formats[0];
    });
    this.route.paramMap.subscribe(params => {
      const walletId = params.get('walletId');
      if (walletId != null) {
        this.walletId = walletId;
        this.editingName = false;
        this.loadDetails();
        this.loadMonth();
      }
    })
  }

  saveName(): void {
    const name = this.nameDraft.trim();
    if (!this.editingName || !name) {
      return;
    }
    if (name === this.wallet.name) {
      this.cancelName();
      return;
    }
    this.walletService.updateWallet(this.walletId, name, this.wallet.version).subscribe({
      next: () => {
        this.editingName = false;
        this.loadDetails();
      },
      error: (error: unknown) => {
        if (isVersionConflict(error)) {
          this.editingName = false;
          this.loadDetails();
        }
      }
    });
  }

  cancelName(): void {
    this.editingName = false;
    this.nameDraft = this.wallet.name;
  }

  openBalanceDialog(): void {
    this.dialog.open(WalletBalanceDialogComponent, {data: {balance: this.wallet.balance}, width: '400px'})
      .afterClosed()
      .subscribe((balance?: number) => {
        if (balance === undefined || balance === null) {
          return;
        }
        this.walletService.updateBalance(this.walletId, balance, this.wallet.version).subscribe({
          next: () => this.loadDetails(),
          error: (error: unknown) => {
            if (isVersionConflict(error)) this.loadDetails();
          }
        });
      });
  }

  monthLabel(): string {
    return this.month.toLocaleDateString('en-US', {month: 'long', year: 'numeric'});
  }

  changeMonth(delta: number): void {
    this.month = new Date(this.month.getFullYear(), this.month.getMonth() + delta, 1);
    this.loadMonth();
  }

  private loadMonth(): void {
    this.loadReceipts(this.walletId);
    this.loadTransactions(this.walletId);
  }

  private monthParam(): string {
    return `${this.month.getFullYear()}-${String(this.month.getMonth() + 1).padStart(2, '0')}`;
  }

  getReceipts(): WalletReceipt[] {
    return this.receipts;
  }

  importFile(input: HTMLInputElement): void {
    const file = input.files?.[0];
    input.value = '';
    if (!file || !this.selectedFormat) {
      return;
    }
    this.importing = true;
    this.transactionService.importTransactions(this.wallet.id, file, this.selectedFormat).subscribe({
      next: (res) => {
        this.importing = false;
        this.snackBar.open(`Imported ${res.imported}, skipped ${res.skipped}`, 'OK', {duration: 4000});
        this.loadTransactions(this.walletId);
        this.loadDetails();
      },
      error: () => this.importing = false,
    });
  }

  formatLabel(format: BankStatementFormat): string {
    return BANK_STATEMENT_FORMAT_LABELS[format] ?? format;
  }

  attachReceipt(transaction: WalletTransaction): void {
    this.receiptService.getAttachableReceipts(this.walletId).subscribe((res) => {
      this.dialog.open(AttachReceiptDialogComponent, {data: {receipts: res.receipts}, width: '480px'})
        .afterClosed()
        .subscribe((receiptId?: string) => {
          if (!receiptId) {
            return;
          }
          this.transactionService.attachReceipt(transaction.id, receiptId, transaction.version)
            .subscribe(() => this.loadTransactions(this.walletId));
        });
    });
  }

  addReceipt(transaction: WalletTransaction): void {
    this.router.navigate(['/wallets', this.walletId, 'receipts', 'new'], {
      queryParams: {transactionId: transaction.id, transactionVersion: transaction.version},
    });
  }

  detachReceipt(transaction: WalletTransaction): void {
    this.transactionService.detachReceipt(transaction.id, transaction.version)
      .subscribe(() => this.loadTransactions(this.walletId));
  }

  markTransfer(transaction: WalletTransaction): void {
    const wallets = this.walletService.wallets().filter(wallet => wallet.id !== this.walletId);
    this.dialog.open(TransferDialogComponent, {data: {transaction, wallets}, width: '480px'})
      .afterClosed()
      .subscribe((walletId?: string) => {
        if (!walletId) return;
        this.transactionService.markTransfer(transaction.id, walletId, transaction.version).subscribe(() => {
          this.loadTransactions(this.walletId);
          this.loadDetails();
        });
      });
  }

  unmarkTransfer(transaction: WalletTransaction): void {
    this.transactionService.unmarkTransfer(transaction.id, transaction.version).subscribe(() => {
      this.loadTransactions(this.walletId);
      this.loadDetails();
    });
  }

  changeCategory(change: TransactionCategoryChange): void {
    this.transactionService.updateCategory(change.transaction.id, change.categoryId, change.transaction.version)
      .subscribe(() => this.loadTransactions(this.walletId));
  }

  deleteTransaction(transaction: WalletTransaction): void {
    this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Delete transaction',
        message: 'Delete this transaction? It will be imported again if it is in the next CSV file.',
        confirmLabel: 'Delete',
      },
    }).afterClosed().subscribe((confirmed: boolean) => {
      if (confirmed) {
        this.transactionService.deleteTransaction(transaction.id).subscribe(() => {
          this.loadTransactions(this.walletId);
          this.loadDetails();
        });
      }
    });
  }

  private loadDetails(): void {
    this.walletService.getWalletDetails(this.walletId).subscribe((res) => {
      this.wallet = res;
      if (!this.editingName) this.nameDraft = res.name;
    });
    this.walletService.loadWallets();
  }

  private loadReceipts(walletId: string): void {
    this.receiptService.getWalletReceipts(walletId, this.monthParam()).subscribe((res) => {
      this.receipts = res.receipts;
    });
  }

  splitTransaction(transaction: WalletTransaction): void {
    this.debtService.getPersons().subscribe(({items}) => {
      const alreadySplit = (this.debts.get(transaction.id) ?? []).reduce((sum, debt) => sum + debt.amount, 0);
      this.dialog.open(SplitDialogComponent, {data: {transaction, persons: items, alreadySplit}, width: '520px'})
        .afterClosed()
        .subscribe((saved?: boolean) => {
          if (saved) this.loadTransactions(this.walletId);
        });
    });
  }

  private loadTransactions(walletId: string): void {
    this.transactionService.getWalletTransactions(walletId, this.monthParam()).subscribe((res) => {
      this.transactions = res.transactions;
    });
    this.debtService.getDebtsByTransaction(this.walletId).subscribe(debts => this.debts = debts);
  }
}
