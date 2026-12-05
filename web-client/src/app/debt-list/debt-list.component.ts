import {Component, computed, inject, signal} from '@angular/core';
import {DatePipe, DecimalPipe, PercentPipe} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {MatProgressBarModule} from '@angular/material/progress-bar';
import {MatSlideToggleModule} from '@angular/material/slide-toggle';
import {MatTooltipModule} from '@angular/material/tooltip';
import {MatDialog} from '@angular/material/dialog';
import {DebtService} from '../service/debt.service';
import {Debt, DebtListResponse, PersonDebts} from '../model/debt.model';
import {isVersionConflict} from '../error/version-conflict';
import {ConfirmDialogComponent} from '../component/confirm-dialog/confirm-dialog.component';

@Component({
  selector: 'app-debt-list',
  imports: [DatePipe, DecimalPipe, PercentPipe, FormsModule, MatButtonModule, MatIconModule, MatProgressBarModule, MatSlideToggleModule,
    MatTooltipModule],
  templateUrl: './debt-list.component.html',
  styleUrl: './debt-list.component.scss',
})
export class DebtListComponent {
  private readonly debtService = inject(DebtService);
  private readonly dialog = inject(MatDialog);
  readonly debts = signal<DebtListResponse | null>(null);
  readonly showSettled = signal(false);
  readonly persons = computed(() => {
    const persons = this.debts()?.persons ?? [];
    if (this.showSettled()) return persons.filter(person => person.debts.length > 0);
    return persons
      .map(person => ({...person, debts: person.debts.filter(debt => debt.remaining > 0)}))
      .filter(person => person.debts.length > 0);
  });
  returnedDrafts = new Map<string, number | null>();

  constructor() {
    this.load();
  }

  progress(returned: number, amount: number): number {
    return amount > 0 ? Math.min(100, returned / amount * 100) : 0;
  }

  returnedDraft(debt: Debt): number | null {
    return this.returnedDrafts.has(debt.id) ? this.returnedDrafts.get(debt.id)! : debt.returnedAmount;
  }

  saveReturned(debt: Debt, value: number | null): void {
    if (value === null || value === debt.returnedAmount) {
      this.returnedDrafts.delete(debt.id);
      return;
    }
    this.update(debt, value);
  }

  settle(debt: Debt): void {
    this.update(debt, debt.amount);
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

  private update(debt: Debt, returnedAmount: number): void {
    this.debtService.updateDebt(debt.id, debt.amount, returnedAmount, debt.version).subscribe({
      next: () => this.load(),
      error: (error: unknown) => {
        this.returnedDrafts.delete(debt.id);
        if (isVersionConflict(error)) this.load();
      },
    });
  }

  private load(): void {
    this.debtService.getDebts().subscribe(debts => {
      this.returnedDrafts.clear();
      this.debts.set(debts);
    });
  }
}
