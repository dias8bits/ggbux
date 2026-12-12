import { DatePipe } from '@angular/common';
import { Component, computed, DestroyRef, inject, input, output, signal } from '@angular/core';
import { AdminOrder } from '../../core/models';
import { BrlPipe } from '../../shared/brl-pipe';
import { CoinsPipe } from '../../shared/coins-pipe';
import { DeliverAction } from './deliver-action';
import { DeliveryState } from './delivery-state';

@Component({
  selector: 'app-delivery-queue',
  imports: [BrlPipe, CoinsPipe, DatePipe, DeliverAction],
  template: `
    <section class="queue" aria-labelledby="queue-title">
      <header>
        <h2 id="queue-title">Entregar agora</h2>
        <span class="muted">
          @if (total() > orders().length) {
            {{ orders().length }} mais antigos de {{ total() }} pagos
          } @else {
            Quem pagou primeiro aparece primeiro
          }
        </span>
      </header>

      @if (sorted().length) {
        <ol>
          @for (order of sorted(); track order.id) {
            <li>
              <div class="who">
                <strong class="nick">{{ order.gameNick }}</strong>
                <span class="muted">
                  {{ order.discord }} ·
                  <time [attr.datetime]="order.paidAt ?? order.createdAt" [title]="order.paidAt ?? order.createdAt | date: 'dd/MM HH:mm'">pago {{ waiting(order) }}</time>
                </span>
              </div>
              <div class="what">
                <strong>{{ order.quantity | coins }}</strong>
                <span class="muted">{{ order.amountCents | brl }}</span>
              </div>
              <app-deliver-action [order]="order" [state]="state()" (deliver)="deliver.emit($event)" (undo)="undo.emit($event)" />
            </li>
          }
        </ol>
      } @else {
        <p class="empty">Nenhum pedido pago esperando entrega.</p>
      }
    </section>
  `,
  styles: `
    .queue {
      border: 2px solid var(--black);
    }
    header {
      display: flex;
      justify-content: space-between;
      align-items: baseline;
      flex-wrap: wrap;
      gap: 4px 16px;
      padding: 16px;
      border-bottom: 2px solid var(--black);
    }
    header h2 {
      font-size: 1.6rem;
    }
    header span {
      font-size: 0.85rem;
    }
    ol {
      list-style: none;
      margin: 0;
      padding: 0;
    }
    li {
      display: grid;
      grid-template-columns: minmax(0, 1fr) auto auto;
      align-items: center;
      gap: 24px;
      padding: 14px 16px;
    }
    li + li {
      border-top: 1px solid var(--line);
    }
    .who,
    .what {
      display: flex;
      flex-direction: column;
      gap: 2px;
      min-width: 0;
    }
    .nick {
      font-size: 1.25rem;
      overflow-wrap: anywhere;
    }
    .who span,
    .what span {
      font-size: 0.85rem;
      overflow-wrap: anywhere;
    }
    .what {
      text-align: right;
    }
    .what strong {
      font-family: var(--condensed);
      font-size: 1.4rem;
      font-variant-numeric: tabular-nums;
    }
    .empty {
      margin: 0;
      padding: 24px 16px;
      color: var(--gray);
    }
    @media (max-width: 640px) {
      li {
        grid-template-columns: minmax(0, 1fr) auto;
      }
      li app-deliver-action {
        grid-column: 1 / -1;
        justify-content: stretch;
      }
    }
  `,
})
export class DeliveryQueue {
  readonly orders = input.required<AdminOrder[]>();
  readonly total = input(0);
  readonly state = input.required<DeliveryState>();
  readonly deliver = output<string>();
  readonly undo = output<string>();

  private readonly now = signal(Date.now());

  constructor() {
    const timer = setInterval(() => this.now.set(Date.now()), 30000);
    inject(DestroyRef).onDestroy(() => clearInterval(timer));
  }

  protected waiting(order: AdminOrder): string {
    const minutes = Math.max(0, Math.floor((this.now() - Date.parse(order.paidAt ?? order.createdAt)) / 60000));
    if (minutes < 1) {
      return 'agora';
    }
    if (minutes < 60) {
      return `há ${minutes} min`;
    }
    const hours = Math.floor(minutes / 60);
    if (hours < 24) {
      return `há ${hours} h`;
    }
    const days = Math.floor(hours / 24);
    return days === 1 ? 'há 1 dia' : `há ${days} dias`;
  }

  protected readonly sorted = computed(() =>
    [...this.orders()].sort((a, b) => (a.paidAt ?? a.createdAt).localeCompare(b.paidAt ?? b.createdAt)),
  );
}
