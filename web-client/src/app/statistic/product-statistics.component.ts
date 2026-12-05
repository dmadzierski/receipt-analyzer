import {Component, computed, effect, inject, signal, ViewChild} from '@angular/core';
import {DatePipe, DecimalPipe} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {provideNativeDateAdapter} from '@angular/material/core';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {MatDatepickerModule} from '@angular/material/datepicker';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatSelectModule} from '@angular/material/select';
import {MatSlideToggleModule} from '@angular/material/slide-toggle';
import {MatSort, MatSortModule} from '@angular/material/sort';
import {MatTableDataSource, MatTableModule} from '@angular/material/table';
import {forkJoin, Subscription} from 'rxjs';
import {WalletService} from '../service/wallet-service';
import {StatisticsService} from '../service/statistics.service';
import {ProductCategoryService} from '../service/product-category.service';
import {CategoryStatistics, ProductStatistics} from '../model/statistics.model';
import {CategoryChartComponent, CategorySlice} from './category-chart.component';

const SERIES_COLORS = ['#2a78d6', '#eb6834', '#1baf7a', '#eda100', '#e87ba4', '#008300', '#6250d6'];
const NO_CATEGORY_COLOR = '#a3a39c';
const OTHER_COLOR = '#6b6b66';

@Component({
  selector: 'app-product-statistics',
  imports: [
    CategoryChartComponent,
    DatePipe,
    DecimalPipe,
    MatButtonModule,
    MatIconModule,
    FormsModule,
    MatDatepickerModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatSlideToggleModule,
    MatSortModule,
    MatTableModule
  ],
  providers: [provideNativeDateAdapter()],
  templateUrl: './product-statistics.component.html',
  styleUrl: './product-statistics.component.scss',
})
export class ProductStatisticsComponent {
  private readonly statisticsService = inject(StatisticsService);
  readonly wallets = inject(WalletService).wallets;

  readonly columns = ['name', 'totalSpent', 'purchaseCount', 'quantity', 'averageUnitPrice', 'minUnitPrice', 'maxUnitPrice'];
  readonly dataSource = new MatTableDataSource<ProductStatistics>([]);
  readonly totalSpent = signal<number | null>(null);
  readonly categorySlices = signal<CategorySlice[]>([]);
  readonly categoryTotal = signal(0);
  readonly selectedCategory = signal<string | null>(null);
  private readonly categoryGroups = signal(new Map<string, CategoryStatistics[]>());
  readonly selectedDetails = computed(() => {
    const key = this.selectedCategory();
    const slice = this.categorySlices().find(candidate => candidate.key === key);
    if (!key || !slice) return null;
    const groups = this.categoryGroups().get(key) ?? [];
    return {
      slice,
      products: groups.flatMap(group => group.products).sort((a, b) => b.amount - a.amount),
      transactions: groups.flatMap(group => group.transactions)
        .sort((a, b) => b.transactionDate.localeCompare(a.transactionDate))
    };
  });
  walletIds: string[] = [];
  hideTransfers = true;
  from: Date | null;
  to: Date | null;
  private categoryNames = new Map<string, string>();
  private walletsSelected = false;
  private request?: Subscription;

  constructor() {
    const today = new Date();
    this.from = new Date(today.getFullYear(), today.getMonth(), 1);
    this.to = new Date(today.getFullYear(), today.getMonth() + 1, 0);
    inject(ProductCategoryService).getProductCategoryList().subscribe(response => {
      this.categoryNames = new Map(response.items.map(category => [category.id, category.name]));
      this.load();
    });
    effect(() => {
      const wallets = this.wallets();
      if (this.walletsSelected || wallets.length === 0) return;
      this.walletsSelected = true;
      this.walletIds = wallets.map(wallet => wallet.id);
      this.load();
    });
  }

  @ViewChild(MatSort)
  set sort(sort: MatSort) {
    this.dataSource.sort = sort;
  }

  load() {
    this.request?.unsubscribe();
    if (!this.from || !this.to) return;
    if (this.walletIds.length === 0) {
      this.dataSource.data = [];
      this.totalSpent.set(0);
      this.categorySlices.set([]);
      this.categoryTotal.set(0);
      this.selectedCategory.set(null);
      return;
    }
    this.request = forkJoin({
      products: this.statisticsService.getProductStatistics(this.walletIds, this.from, this.to),
      categories: this.statisticsService.getCategoryStatistics(this.walletIds, this.from, this.to, !this.hideTransfers)
    }).subscribe(({products, categories}) => {
      this.dataSource.data = products.products;
      this.totalSpent.set(products.totalSpent);
      this.categorySlices.set(this.toSlices(categories.categories));
      this.categoryTotal.set(categories.totalSpent);
    });
  }

  private toSlices(categories: CategoryStatistics[]): CategorySlice[] {
    const named = categories.filter(category => category.categoryId !== null);
    const uncategorized = categories.find(category => category.categoryId === null);
    const shown = named.length > SERIES_COLORS.length ? named.slice(0, SERIES_COLORS.length - 1) : named;
    const groups = new Map<string, CategoryStatistics[]>(shown.map(category => [category.categoryId!, [category]]));
    if (named.length > shown.length) groups.set('other', named.slice(shown.length));
    if (uncategorized) groups.set('none', [uncategorized]);
    this.categoryGroups.set(groups);
    if (this.selectedCategory() && !groups.has(this.selectedCategory()!)) this.selectedCategory.set(null);
    const slices: CategorySlice[] = shown.map((category, index) => ({
      key: category.categoryId!,
      label: this.categoryNames.get(category.categoryId!) ?? 'Unknown category',
      amount: category.amount,
      color: SERIES_COLORS[index]
    }));
    const rest = named.slice(shown.length);
    if (rest.length) {
      slices.push({key: 'other', label: 'Other categories', amount: rest.reduce((sum, c) => sum + c.amount, 0), color: OTHER_COLOR});
    }
    if (uncategorized) {
      slices.push({key: 'none', label: 'No category', amount: uncategorized.amount, color: NO_CATEGORY_COLOR});
    }
    return slices;
  }
}
