import {Component, inject, signal} from '@angular/core';
import {DecimalPipe} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {MatButtonModule} from '@angular/material/button';
import {MAT_DIALOG_DATA, MatDialogModule, MatDialogRef} from '@angular/material/dialog';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatIconModule} from '@angular/material/icon';
import {MatInputModule} from '@angular/material/input';
import {MatSelectModule} from '@angular/material/select';
import {WalletTransaction} from '../../model/transaction.model';
import {Person} from '../../model/debt.model';
import {DebtService} from '../../service/debt.service';

export interface SplitDialogData {
  transaction: WalletTransaction;
  persons: Person[];
  alreadySplit: number;
}

interface SplitRow {
  personId: string | null;
  amount: number | null;
}

const NEW_PERSON = '__new__';

@Component({
  selector: 'app-split-dialog',
  imports: [DecimalPipe, FormsModule, MatButtonModule, MatDialogModule, MatFormFieldModule, MatIconModule, MatInputModule, MatSelectModule],
  templateUrl: './split-dialog.component.html',
  styleUrl: './split-dialog.component.scss',
})
export class SplitDialogComponent {
  private readonly dialogRef = inject(MatDialogRef<SplitDialogComponent, boolean>);
  private readonly debtService = inject(DebtService);
  readonly data = inject<SplitDialogData>(MAT_DIALOG_DATA);
  readonly newPerson = NEW_PERSON;
  readonly persons = signal<Person[]>(this.data.persons);
  rows: SplitRow[] = [{personId: null, amount: null}];
  newPersonRow: SplitRow | null = null;
  newPersonName = '';
  saving = false;

  get total(): number {
    return Math.abs(this.data.transaction.amount);
  }

  get available(): number {
    return round(this.total - this.data.alreadySplit);
  }

  get othersOwe(): number {
    return round(this.rows.reduce((sum, row) => sum + (row.amount ?? 0), 0));
  }

  get yourShare(): number {
    return round(this.available - this.othersOwe);
  }

  get valid(): boolean {
    const personIds = this.rows.map(row => row.personId);
    return this.rows.length > 0
      && this.rows.every(row => row.personId && row.personId !== NEW_PERSON && (row.amount ?? 0) > 0)
      && new Set(personIds).size === personIds.length
      && this.yourShare >= 0;
  }

  personChanged(row: SplitRow): void {
    if (row.personId === NEW_PERSON) {
      this.newPersonRow = row;
      this.newPersonName = '';
    }
  }

  addPerson(): void {
    const name = this.newPersonName.trim();
    const row = this.newPersonRow;
    if (!name || !row) return;
    this.debtService.createPerson(name).subscribe(({id}) => {
      this.persons.update(persons => [...persons, {id, name}].sort((a, b) => a.name.localeCompare(b.name)));
      row.personId = id;
      this.newPersonRow = null;
    });
  }

  cancelNewPerson(): void {
    if (this.newPersonRow) this.newPersonRow.personId = null;
    this.newPersonRow = null;
  }

  addRow(): void {
    this.rows.push({personId: null, amount: null});
  }

  removeRow(row: SplitRow): void {
    this.rows = this.rows.filter(candidate => candidate !== row);
    if (this.newPersonRow === row) this.newPersonRow = null;
  }

  splitEqually(): void {
    const share = Math.floor(this.available / (this.rows.length + 1) * 100) / 100;
    this.rows.forEach(row => row.amount = share);
  }

  save(): void {
    if (!this.valid) return;
    this.saving = true;
    const debts = this.rows.map(row => ({personId: row.personId!, amount: row.amount!}));
    this.debtService.createDebts(this.data.transaction.id, debts).subscribe({
      next: () => this.dialogRef.close(true),
      error: () => this.saving = false,
    });
  }
}

function round(value: number): number {
  return Math.round(value * 100) / 100;
}
