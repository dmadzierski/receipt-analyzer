import {Component, EventEmitter, inject, Input, Output} from '@angular/core';
import {WalletService} from '../../service/wallet-service';
import {DatePipe, DecimalPipe} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {RouterModule} from '@angular/router';
import {MatTableModule} from '@angular/material/table';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {MatChipsModule} from '@angular/material/chips';
import {MatTooltipModule} from '@angular/material/tooltip';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatSelectModule} from '@angular/material/select';
import {ReceiptCategoryAmount, WalletTransaction} from '../../model/transaction.model';
import {ProductCategory} from '../../model/product-category.model';
import {TransactionDebt} from '../../model/debt.model';

export interface TransactionCategoryChange {
  transaction: WalletTransaction;
  categoryId: string | null;
}

@Component({
  selector: 'transaction-list',
  templateUrl: './transaction-list.component.html',
  styleUrl: './transaction-list.component.scss',
  imports: [MatTableModule, MatButtonModule, MatIconModule, MatChipsModule, MatTooltipModule, MatFormFieldModule, MatInputModule,
    MatSelectModule, FormsModule, RouterModule, DatePipe, DecimalPipe],
})
export class TransactionListComponent {
  private readonly viewColumns = ['transactionDate', 'counterparty', 'description', 'category', 'amount', 'debts', 'receipt'];
  private readonly editColumns = [...this.viewColumns, 'actions'];
  filterText = '';
  editing = false;
  public categoryList: ProductCategory[] = [];
  private categoryNames = new Map<string, string>();

  @Input()
  public transactions: WalletTransaction[] = [];

  @Input()
  public debts: Map<string, TransactionDebt[]> = new Map();

  @Input()
  public set categories(categories: ProductCategory[]) {
    this.categoryList = categories;
    this.categoryNames = new Map(categories.map(category => [category.id, category.name]));
  }

  @Output()
  public attach = new EventEmitter<WalletTransaction>();

  @Output()
  public addReceipt = new EventEmitter<WalletTransaction>();

  @Output()
  public detach = new EventEmitter<WalletTransaction>();

  @Output()
  public remove = new EventEmitter<WalletTransaction>();

  @Output()
  public categoryChange = new EventEmitter<TransactionCategoryChange>();

  @Output()
  public split = new EventEmitter<WalletTransaction>();

  @Output()
  public transfer = new EventEmitter<WalletTransaction>();

  @Output()
  public untransfer = new EventEmitter<WalletTransaction>();

  private readonly wallets = inject(WalletService).wallets;

  columns(): string[] {
    return this.editing ? this.editColumns : this.viewColumns;
  }

  filteredTransactions(): WalletTransaction[] {
    const filter = this.filterText.trim().toLocaleLowerCase();
    if (!filter) {
      return this.transactions;
    }
    return this.transactions.filter(transaction =>
      [transaction.senderName, transaction.recipientName, transaction.description, ...this.categoryNamesOf(transaction)]
        .some(value => value?.toLocaleLowerCase().includes(filter)));
  }

  counterparty(transaction: WalletTransaction): string {
    const name = transaction.amount < 0 ? transaction.recipientName : transaction.senderName;
    return name ?? '';
  }

  categoryName(categoryId: string | null | undefined): string {
    return (categoryId && this.categoryNames.get(categoryId)) || 'Uncategorized';
  }

  receiptCategoryLabel(category: ReceiptCategoryAmount): string {
    return `${this.categoryName(category.categoryId)} ${category.amount.toFixed(2)} zł`;
  }

  transferLabel(transaction: WalletTransaction): string {
    const name = this.wallets().find(wallet => wallet.id === transaction.transferWalletId)?.name ?? 'another wallet';
    return transaction.amount < 0 ? `to ${name}` : `from ${name}`;
  }

  changeCategory(transaction: WalletTransaction, categoryId: string | null): void {
    if ((transaction.categoryId ?? null) !== categoryId) {
      this.categoryChange.emit({transaction, categoryId});
    }
  }

  private categoryNamesOf(transaction: WalletTransaction): string[] {
    if (transaction.receiptId) {
      return (transaction.receiptCategories ?? []).map(category => this.categoryName(category.categoryId));
    }
    return transaction.categoryId ? [this.categoryName(transaction.categoryId)] : [];
  }
}
