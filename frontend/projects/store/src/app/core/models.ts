export type OrderStatus = 'PENDING' | 'PAID' | 'DELIVERED' | 'EXPIRED' | 'NEEDS_REFUND';

export interface StoreInfo {
  open: boolean;
  stock: number;
  priceCentsPerUnit: number;
  minQuantity: number;
  maxQuantity: number;
  closedMessage: string;
}

export interface CheckoutRequest {
  quantity: number;
  email: string;
  discord: string;
  gameNick: string;
}

export interface Order {
  id: string;
  status: OrderStatus;
  quantity: number;
  amountCents: number;
  pixCopyPaste: string | null;
  pixQrImageUrl: string | null;
  pixHostedInstructionsUrl: string | null;
  expiresAt: string;
}

export interface Problem {
  status: number;
  title?: string;
  detail?: string;
  code?: string;
  errors?: Record<string, string>;
}
