export interface ProductStatisticsResponse {
  totalSpent: number;
  products: ProductStatistics[];
}

export interface ProductStatistics {
  productId: string | null;
  name: string | null;
  totalSpent: number;
  purchaseCount: number;
  quantity: number;
  averageUnitPrice: number | null;
  minUnitPrice: number | null;
  maxUnitPrice: number | null;
}

export interface CategoryStatisticsResponse {
  totalSpent: number;
  categories: CategoryStatistics[];
}

export interface CategoryStatistics {
  categoryId: string | null;
  amount: number;
  products: CategoryProduct[];
  transactions: CategoryTransaction[];
}

export interface CategoryProduct {
  productId: string | null;
  name: string | null;
  amount: number;
  itemCount: number;
}

export interface CategoryTransaction {
  id: string;
  transactionDate: string;
  counterparty: string | null;
  description: string | null;
  amount: number;
}
