import {inject, Injectable} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';
import {CategoryStatisticsResponse, ProductStatisticsResponse} from '../model/statistics.model';

@Injectable({
  providedIn: 'root',
})
export class StatisticsService {

  private readonly httpClient = inject(HttpClient);

  getProductStatistics(walletIds: string[], from: Date, to: Date) {
    return this.httpClient.get<ProductStatisticsResponse>('/api/statistics/products', {params: this.params(walletIds, from, to)});
  }

  getCategoryStatistics(walletIds: string[], from: Date, to: Date, includeTransfers: boolean) {
    return this.httpClient.get<CategoryStatisticsResponse>('/api/statistics/categories',
      {params: this.params(walletIds, from, to).set('includeTransfers', includeTransfers)});
  }

  private params(walletIds: string[], from: Date, to: Date) {
    return new HttpParams()
      .set('walletIds', walletIds.join(','))
      .set('from', this.toIsoDate(from))
      .set('to', this.toIsoDate(to));
  }

  private toIsoDate(date: Date) {
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    return `${date.getFullYear()}-${month}-${day}`;
  }
}
