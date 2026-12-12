import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, DestroyRef, effect, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { interval, startWith } from 'rxjs';
import { AdminApi } from '../../core/admin-api';
import { Auth } from '../../core/auth';
import { AdminOrder, OrderStatus, Page, Settings, Summary } from '../../core/models';
import { DeliveryQueue } from './delivery-queue';
import { DeliveryState } from './delivery-state';
import { OrdersTable } from './orders-table';
import { PasswordForm } from './password-form';
import { SettingsForm } from './settings-form';
import { SummaryCards } from './summary-cards';

const REFRESH_MS = 15000;
const UNDO_MS = 5000;
const TITLE = 'Admin';
const SOUND_KEY = 'admin.sound';

@Component({
  selector: 'app-dashboard-page',
  imports: [DeliveryQueue, OrdersTable, PasswordForm, SettingsForm, SummaryCards],
  templateUrl: './dashboard-page.html',
  styleUrl: './dashboard-page.css',
})
export class DashboardPage implements OnInit {
  private readonly api = inject(AdminApi);
  private readonly auth = inject(Auth);
  private readonly destroyRef = inject(DestroyRef);
  private readonly timers = new Map<string, ReturnType<typeof setTimeout>>();
  private lastPaid: number | null = null;

  protected readonly settings = signal<Settings | null>(null);
  protected readonly summary = signal<Summary | null>(null);
  protected readonly orders = signal<Page<AdminOrder> | null>(null);
  protected readonly queue = signal<Page<AdminOrder> | null>(null);
  protected readonly status = signal<OrderStatus | null>(null);
  protected readonly saving = signal(false);
  protected readonly message = signal<{ text: string; error: boolean } | null>(null);
  protected readonly statusError = signal<string | null>(null);
  protected readonly confirmClose = signal(false);
  protected readonly sound = signal(this.readSound());
  protected readonly delivery = signal<DeliveryState>({ scheduled: [], sending: [], failed: {} });
  protected readonly toDeliver = computed(() => this.summary()?.ordersByStatus['PAID'] ?? 0);
  protected readonly awaitingPix = computed(() => this.summary()?.ordersByStatus['PENDING'] ?? 0);

  constructor() {
    effect(() => {
      const count = this.toDeliver();
      document.title = count > 0 ? `(${count}) ${TITLE}` : TITLE;
    });
    this.destroyRef.onDestroy(() => {
      this.timers.forEach((timer) => clearTimeout(timer));
      document.title = TITLE;
    });
  }

  ngOnInit(): void {
    this.api.getSettings().subscribe((settings) => this.settings.set(settings));

    interval(REFRESH_MS)
      .pipe(startWith(0), takeUntilDestroyed(this.destroyRef))
      .subscribe((tick) => this.refresh(tick > 0));
  }

  protected refresh(background = false): void {
    this.api.getSummary().subscribe((summary) => {
      const paid = summary.ordersByStatus['PAID'] ?? 0;
      if (background && this.lastPaid !== null && paid > this.lastPaid && this.sound()) {
        this.beep();
      }
      this.lastPaid = paid;
      this.summary.set(summary);
    });
    this.loadOrders(this.orders()?.page ?? 0);
    this.loadQueue();
  }

  protected loadQueue(): void {
    this.api.getOrders('PAID', 0).subscribe((first) => {
      if (first.totalPages > 1) {
        this.api.getOrders('PAID', first.totalPages - 1).subscribe((oldest) => this.queue.set(oldest));
      } else {
        this.queue.set(first);
      }
    });
  }

  protected toggleOpen(): void {
    const settings = this.settings();
    if (!settings) {
      return;
    }
    if (settings.open && !this.confirmClose() && (this.toDeliver() > 0 || this.awaitingPix() > 0)) {
      this.confirmClose.set(true);
      return;
    }
    this.confirmClose.set(false);
    this.statusError.set(null);
    this.saving.set(true);
    this.api.updateSettings({ ...settings, open: !settings.open }).subscribe({
      next: (saved) => {
        this.settings.set(saved);
        this.saving.set(false);
      },
      error: (response: HttpErrorResponse) => {
        this.saving.set(false);
        this.statusError.set(response.error?.detail ?? 'Não foi possível mudar o estado da loja. Tente de novo.');
      },
    });
  }

  protected saveSettings(settings: Settings): void {
    this.saving.set(true);
    this.message.set(null);
    this.api.updateSettings({ ...settings, open: this.settings()?.open ?? settings.open }).subscribe({
      next: (saved) => {
        this.settings.set(saved);
        this.saving.set(false);
        this.message.set({ text: 'Configurações salvas.', error: false });
        setTimeout(() => this.message.set(null), 4000);
      },
      error: (response: HttpErrorResponse) => {
        this.saving.set(false);
        this.message.set({ text: response.error?.detail ?? 'Não foi possível salvar. Suas alterações continuam no formulário.', error: true });
      },
    });
  }

  protected filter(status: OrderStatus | null): void {
    this.status.set(status);
    this.loadOrders(0);
  }

  protected showStatus(status: OrderStatus): void {
    this.filter(status);
    document.getElementById('orders')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }

  protected loadOrders(page: number): void {
    this.api.getOrders(this.status(), page).subscribe((orders) => this.orders.set(orders));
  }

  protected deliver(id: string): void {
    const state = this.delivery();
    if (state.scheduled.includes(id) || state.sending.includes(id)) {
      return;
    }
    this.update((s) => ({ ...s, scheduled: [...s.scheduled, id], failed: omit(s.failed, id) }));
    this.timers.set(id, setTimeout(() => this.send(id), UNDO_MS));
  }

  protected undo(id: string): void {
    clearTimeout(this.timers.get(id));
    this.timers.delete(id);
    this.update((s) => ({ ...s, scheduled: s.scheduled.filter((x) => x !== id) }));
  }

  protected toggleSound(): void {
    const on = !this.sound();
    this.sound.set(on);
    try {
      localStorage.setItem(SOUND_KEY, on ? '1' : '0');
    } catch {}
    if (on) {
      this.beep();
    }
  }

  protected logout(): void {
    this.auth.logout();
  }

  private send(id: string): void {
    this.timers.delete(id);
    this.update((s) => ({ ...s, scheduled: s.scheduled.filter((x) => x !== id), sending: [...s.sending, id] }));
    this.api.markDelivered(id).subscribe({
      next: () => {
        this.update((s) => ({ ...s, sending: s.sending.filter((x) => x !== id) }));
        this.refresh();
      },
      error: (response: HttpErrorResponse) => {
        const message =
          response.status === 0 || response.status >= 500
            ? 'Sem resposta da API. O pedido continua como pago.'
            : (response.error?.detail ?? 'Não foi possível marcar como entregue.');
        this.update((s) => ({
          ...s,
          sending: s.sending.filter((x) => x !== id),
          failed: { ...s.failed, [id]: message },
        }));
        this.refresh();
      },
    });
  }

  private update(change: (state: DeliveryState) => DeliveryState): void {
    this.delivery.update(change);
  }

  private readSound(): boolean {
    try {
      return localStorage.getItem(SOUND_KEY) === '1';
    } catch {
      return false;
    }
  }

  private beep(): void {
    try {
      const context = new AudioContext();
      const oscillator = context.createOscillator();
      const gain = context.createGain();
      oscillator.frequency.value = 880;
      gain.gain.setValueAtTime(0.2, context.currentTime);
      gain.gain.exponentialRampToValueAtTime(0.001, context.currentTime + 0.4);
      oscillator.connect(gain).connect(context.destination);
      oscillator.start();
      oscillator.stop(context.currentTime + 0.4);
      oscillator.onended = () => context.close();
    } catch {}
  }
}

function omit(record: Record<string, string>, key: string): Record<string, string> {
  const { [key]: _, ...rest } = record;
  return rest;
}
