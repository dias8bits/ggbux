const KEY = 'coinshop:pending-order';
const GRACE_MS = 2 * 60 * 1000;

export interface PendingOrder {
  id: string;
  expiresAt: string;
}

export function savePendingOrder(order: PendingOrder): void {
  try {
    localStorage.setItem(KEY, JSON.stringify({ id: order.id, expiresAt: order.expiresAt }));
  } catch {}
}

export function readPendingOrder(): PendingOrder | null {
  try {
    const saved = JSON.parse(localStorage.getItem(KEY) ?? 'null') as PendingOrder | null;
    if (!saved?.id || !saved.expiresAt) {
      return null;
    }
    if (Date.parse(saved.expiresAt) + GRACE_MS < Date.now()) {
      clearPendingOrder();
      return null;
    }
    return saved;
  } catch {
    return null;
  }
}

export function clearPendingOrder(id?: string): void {
  try {
    if (!id || readRaw()?.id === id) {
      localStorage.removeItem(KEY);
    }
  } catch {}
}

function readRaw(): PendingOrder | null {
  return JSON.parse(localStorage.getItem(KEY) ?? 'null') as PendingOrder | null;
}
