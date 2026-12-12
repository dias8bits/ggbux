export interface DeliveryState {
  scheduled: string[];
  sending: string[];
  failed: Record<string, string>;
}
