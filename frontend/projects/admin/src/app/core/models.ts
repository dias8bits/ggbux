export type OrderStatus = 'PENDING' | 'PAID' | 'DELIVERED' | 'EXPIRED' | 'NEEDS_REFUND';

export const ORDER_STATUSES: OrderStatus[] = ['PENDING', 'PAID', 'DELIVERED', 'EXPIRED', 'NEEDS_REFUND'];

export interface Settings {
  open: boolean;
  stock: number;
  priceCentsPerUnit: number;
  minQuantity: number;
  maxQuantity: number;
  closedMessage: string;
}

export interface AdminOrder {
  id: string;
  status: OrderStatus;
  quantity: number;
  amountCents: number;
  email: string;
  discord: string;
  gameNick: string;
  createdAt: string;
  expiresAt: string;
  paidAt: string | null;
  deliveredAt: string | null;
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface Summary {
  unitsSold: number;
  revenueCents: number;
  ordersByStatus: Record<OrderStatus, number>;
  pendingOrders: number;
}

export interface LoginResponse {
  token: string;
  expiresAt: string;
}
