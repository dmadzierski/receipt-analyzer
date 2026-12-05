import {Component, computed, effect, inject, signal} from '@angular/core';
import {DatePipe, DecimalPipe, PercentPipe} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {MatButtonModule} from '@angular/material/button';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatIconModule} from '@angular/material/icon';
import {MatProgressBarModule} from '@angular/material/progress-bar';
import {MatSelectModule} from '@angular/material/select';
import {MatSlideToggleModule} from '@angular/material/slide-toggle';
import {MatTooltipModule} from '@angular/material/tooltip';
import {MatDialog} from '@angular/material/dialog';
import {DebtService} from '../service/debt.service';
import {WalletService} from '../service/wallet-service';
import {ProductCategoryService} from '../service/product-category.service';
import {Debt, DebtListResponse, PersonDebts, Repayment, REPAYMENT_KIND_LABELS} from '../model/debt.model';
import {ProductCategory} from '../model/product-category.model';
import {ConfirmDialogComponent} from '../component/confirm-dialog/confirm-dialog.component';
import {RepaymentDialogComponent, RepaymentDialogData} from '../component/repayment-dialog/repayment-dialog.component';

@Component({
  selector: 'app-debt-list',
  imports: [DatePipe, DecimalPipe, PercentPipe, FormsModule, MatButtonModule, MatFormFieldModule, MatIconModule, MatProgressBarModule,
    MatSelectModule, MatSlideToggleModule, MatTooltipModule],
  templateUrl: './debt-list.component.html',
  styleUrl: './debt-list.component.scss',
})
export class DebtListComponent {
  private readonly debtService = inject(DebtService);
  private readonly walletService = inject(WalletService);
  private readonly dialog = inject(MatDialog);
  readonly wallets = this.walletService.wallets;
  readonly kindLabels = REPAYMENT_KIND_LABELS;
  readonly debts = signal<DebtListResponse | null>(null);
  readonly showSettled = signal(false);
  readonly persons = computed(() => {
    const persons = this.debts()?.persons ?? [];
    if (this.showSettled()) return persons.filter(person => person.debts.length > 0);
    return persons
      .map(person => ({...person, debts: person.debts.filter(debt => debt.remaining > 0)}))
      .filter(person => person.debts.length > 0);
  });
  walletIds: string[] = [];
  private categories: ProductCategory[] = [];
  private walletsSelected = false;

  constructor() {
    inject(ProductCategoryService).getProductCategoryList().subscribe(response => this.categories = response.items);
    effect(() => {
      const wallets = this.wallets();
      if (this.walletsSelected || wallets.length === 0) return;
      this.walletsSelected = true;
      this.walletIds = wallets.map(wallet => wallet.id);
      this.load();
    });
  }

  progress(returned: number, amount: number): number {
    return amount > 0 ? Math.min(100, returned / amount * 100) : 0;
  }

  walletName(walletId: string): string {
    return this.wallets().find(wallet => wallet.id === walletId)?.name ?? '';
  }

  categoryName(categoryId: string | null): string {
    return this.categories.find(category => category.id === categoryId)?.name ?? '';
  }

  addRepayment(person: PersonDebts): void {
    const fullPerson = this.debts()?.persons.find(candidate => candidate.id === person.id) ?? person;
    const data: RepaymentDialogData = {
      person: fullPerson,
      wallets: this.wallets().filter(wallet => this.walletIds.includes(wallet.id)),
      categories: this.categories,
    };
    this.dialog.open(RepaymentDialogComponent, {data, width: '640px'}).afterClosed().subscribe((saved: boolean) => {
      if (saved) this.changed();
    });
  }

  removeRepayment(repayment: Repayment, person: PersonDebts): void {
    this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Delete repayment',
        message: `Delete the repayment of ${person.name} (${repayment.amount.toFixed(2)} zł)?`,
        confirmLabel: 'Delete',
      },
    }).afterClosed().subscribe((confirmed: boolean) => {
      if (confirmed) this.debtService.deleteRepayment(repayment.id).subscribe(() => this.changed());
    });
  }

  remove(debt: Debt, person: PersonDebts): void {
    this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Delete debt',
        message: `Delete the debt of ${person.name} (${debt.amount.toFixed(2)} zł)?`,
        confirmLabel: 'Delete',
      },
    }).afterClosed().subscribe((confirmed: boolean) => {
      if (confirmed) this.debtService.deleteDebt(debt.id).subscribe(() => this.load());
    });
  }

  load(): void {
    if (this.walletIds.length === 0) {
      this.debts.set(null);
      return;
    }
    this.debtService.getDebts(this.walletIds).subscribe(debts => this.debts.set(debts));
  }

  private changed(): void {
    this.load();
    this.walletService.loadWallets();
  }
}
