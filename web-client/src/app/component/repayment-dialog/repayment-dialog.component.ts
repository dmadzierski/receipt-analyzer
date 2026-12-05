import {Component, computed, inject, signal} from '@angular/core';
import {DatePipe, DecimalPipe} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {MatAutocompleteModule} from '@angular/material/autocomplete';
import {MatButtonModule} from '@angular/material/button';
import {MAT_DIALOG_DATA, MatDialogModule, MatDialogRef} from '@angular/material/dialog';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatSelectModule} from '@angular/material/select';
import {Debt, IncomingTransaction, PersonDebts, REPAYMENT_KIND_LABELS, RepaymentKind} from '../../model/debt.model';
import {GetWalletListResponseItem} from '../../model/wallet.model';
import {ProductCategory} from '../../model/product-category.model';
import {DebtService} from '../../service/debt.service';

export interface RepaymentDialogData {
  person: PersonDebts;
  wallets: GetWalletListResponseItem[];
  categories: ProductCategory[];
}

interface AllocationRow {
  debt: Debt;
  amount: number | null;
}

@Component({
  selector: 'app-repayment-dialog',
  imports: [DatePipe, DecimalPipe, FormsModule, MatAutocompleteModule, MatButtonModule, MatDialogModule, MatFormFieldModule, MatInputModule, MatSelectModule],
  templateUrl: './repayment-dialog.component.html',
  styleUrl: './repayment-dialog.component.scss',
})
export class RepaymentDialogComponent {
  private readonly dialogRef = inject(MatDialogRef<RepaymentDialogComponent, boolean>);
  private readonly debtService = inject(DebtService);
  readonly data = inject<RepaymentDialogData>(MAT_DIALOG_DATA);
  readonly kinds: RepaymentKind[] = ['CASH', 'TRANSFER', 'PURCHASE'];
  readonly kindLabels = REPAYMENT_KIND_LABELS;
  readonly wallets = this.data.wallets.filter(wallet => this.openDebts(wallet.id).length > 0);
  readonly incoming = signal<IncomingTransaction[]>([]);
  readonly transferSearch = signal('');
  readonly filteredIncoming = computed(() => {
    const phrase = normalize(this.transferSearch());
    return this.incoming().filter(transaction => normalize(this.transferLabel(transaction)).includes(phrase));
  });
  walletId: string | null = this.wallets[0]?.id ?? null;
  kind: RepaymentKind = 'CASH';
  date = toIsoDate(new Date());
  amount: number | null = null;
  description = '';
  categoryId: string | null = null;
  transactionId: string | null = null;
  rows: AllocationRow[] = [];
  saving = false;

  constructor() {
    this.walletChanged();
  }

  get owed(): number {
    return round(this.rows.reduce((sum, row) => sum + row.debt.remaining, 0));
  }

  get allocated(): number {
    return round(this.rows.reduce((sum, row) => sum + (row.amount ?? 0), 0));
  }

  get rowsValid(): boolean {
    return this.rows.every(row => (row.amount ?? 0) >= 0 && (row.amount ?? 0) <= row.debt.remaining);
  }

  get valid(): boolean {
    return !!this.walletId && !!this.date && (this.amount ?? 0) > 0 && this.rowsValid
      && this.allocated === round(this.amount ?? 0) && (this.kind !== 'TRANSFER' || (this.selectedTransaction?.amount ?? 0) >= (this.amount ?? 0));
  }

  get selectedTransaction(): IncomingTransaction | undefined {
    return this.incoming().find(candidate => candidate.id === this.transactionId);
  }

  transferLabel(transaction: IncomingTransaction): string {
    const [year, month, day] = transaction.transactionDate.split('-');
    return `${day}.${month}.${year} · ${transaction.counterparty ?? ''} ${transaction.description ?? ''} · ${transaction.amount.toFixed(2)} zł`
      .replace(/\s+/g, ' ');
  }

  searchTransfers(phrase: string): void {
    this.transferSearch.set(phrase);
    this.transactionId = null;
  }

  transferSelected(transaction: IncomingTransaction): void {
    this.transactionId = transaction.id;
    this.transferSearch.set(this.transferLabel(transaction));
    this.transactionChanged();
  }

  walletChanged(): void {
    this.rows = this.walletId ? this.openDebts(this.walletId).map(debt => ({debt, amount: null})) : [];
    this.transactionId = null;
    this.incoming.set([]);
    this.transferSearch.set('');
    if (this.kind === 'TRANSFER') this.loadIncoming();
    this.distribute();
  }

  kindChanged(): void {
    this.categoryId = null;
    this.transactionId = null;
    this.transferSearch.set('');
    if (this.kind === 'TRANSFER') this.loadIncoming();
  }

  transactionChanged(): void {
    const transaction = this.selectedTransaction;
    if (!transaction) return;
    this.amount = Math.min(transaction.amount, this.owed);
    this.date = transaction.transactionDate;
    if (!this.description) this.description = (transaction.description ?? '').replace(/\s+/g, ' ').trim();
    this.distribute();
  }

  distribute(): void {
    let left = round(this.amount ?? 0);
    this.rows.forEach(row => {
      const amount = round(Math.min(left, row.debt.remaining));
      row.amount = amount > 0 ? amount : null;
      left = round(left - amount);
    });
  }

  save(): void {
    if (!this.valid) return;
    this.saving = true;
    this.debtService.createRepayment({
      walletId: this.walletId!,
      personId: this.data.person.id,
      date: this.date,
      amount: this.amount!,
      kind: this.kind,
      description: this.description.trim() || null,
      categoryId: this.kind === 'PURCHASE' ? this.categoryId : null,
      transactionId: this.kind === 'TRANSFER' ? this.transactionId : null,
      allocations: this.rows
        .filter(row => (row.amount ?? 0) > 0)
        .map(row => ({debtId: row.debt.id, amount: row.amount!})),
    }).subscribe({
      next: () => this.dialogRef.close(true),
      error: () => this.saving = false,
    });
  }

  private loadIncoming(): void {
    if (!this.walletId) return;
    this.debtService.getIncomingTransactions(this.walletId).subscribe(response => this.incoming.set(response.transactions));
  }

  private openDebts(walletId: string): Debt[] {
    return this.data.person.debts.filter(debt => debt.walletId === walletId && debt.remaining > 0);
  }
}

function normalize(value: string): string {
  return value.normalize('NFD').replace(/\p{Diacritic}/gu, '').replace(/,/g, '.').replace(/\s+/g, ' ').toLowerCase().trim();
}

function round(value: number): number {
  return Math.round(value * 100) / 100;
}

function toIsoDate(date: Date): string {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
}
