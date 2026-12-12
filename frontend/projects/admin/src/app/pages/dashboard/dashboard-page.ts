import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { interval, startWith, switchMap } from 'rxjs';
import { AdminApi } from '../../core/admin-api';
import { Auth } from '../../core/auth';
import { AdminOrder, OrderStatus, Page, Settings, Summary } from '../../core/models';
import { OrdersTable } from './orders-table';
import { SettingsForm } from './settings-form';
import { SummaryCards } from './summary-cards';

const REFRESH_MS = 15000;

@Component({
  selector: 'app-dashboard-page',
  imports: [OrdersTable, SettingsForm, SummaryCards],
  templateUrl: './dashboard-page.html',
  styleUrl: './dashboard-page.css',
})
export class DashboardPage implements OnInit {
  private readonly api = inject(AdminApi);
  private readonly auth = inject(Auth);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly settings = signal<Settings | null>(null);
  protected readonly summary = signal<Summary | null>(null);
  protected readonly orders = signal<Page<AdminOrder> | null>(null);
  protected readonly status = signal<OrderStatus | null>(null);
  protected readonly saving = signal(false);
  protected readonly message = signal<string | null>(null);

  ngOnInit(): void {
    this.api.getSettings().subscribe((settings) => this.settings.set(settings));

    interval(REFRESH_MS)
      .pipe(
        startWith(0),
        switchMap(() => this.api.getSummary()),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((summary) => this.summary.set(summary));

    this.loadOrders(0);
  }

  protected toggleOpen(): void {
    const settings = this.settings();
    if (settings) {
      this.saveSettings({ ...settings, open: !settings.open });
    }
  }

  protected saveSettings(settings: Settings): void {
    this.saving.set(true);
    this.message.set(null);
    this.api.updateSettings(settings).subscribe({
      next: (saved) => {
        this.settings.set(saved);
        this.saving.set(false);
        this.message.set('Configurações salvas.');
      },
      error: (response: HttpErrorResponse) => {
        this.saving.set(false);
        this.message.set(response.error?.detail ?? 'Não foi possível salvar.');
      },
    });
  }

  protected filter(status: OrderStatus | null): void {
    this.status.set(status);
    this.loadOrders(0);
  }

  protected loadOrders(page: number): void {
    this.api.getOrders(this.status(), page).subscribe((orders) => this.orders.set(orders));
  }

  protected deliver(id: string): void {
    this.api.markDelivered(id).subscribe(() => {
      this.loadOrders(this.orders()?.page ?? 0);
      this.api.getSummary().subscribe((summary) => this.summary.set(summary));
    });
  }

  protected logout(): void {
    this.auth.logout();
  }
}
