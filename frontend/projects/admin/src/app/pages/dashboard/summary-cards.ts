import { Component, input, output } from '@angular/core';
import { OrderStatus, Summary } from '../../core/models';
import { BrlPipe } from '../../shared/brl-pipe';
import { CoinsPipe } from '../../shared/coins-pipe';

@Component({
  selector: 'app-summary-cards',
  imports: [BrlPipe, CoinsPipe],
  template: `
    <section class="summary" aria-label="Resumo">
      <dl class="key">
        <div>
          <dt>Para entregar</dt>
          <dd><button type="button" class="stat" (click)="show.emit('PAID')" [attr.aria-label]="'Ver pedidos: Para entregar'">{{ summary().ordersByStatus['PAID'] ?? 0 }}</button></dd>
        </div>
        <div>
          <dt>Reembolsar</dt>
          <dd><button type="button" class="stat" (click)="show.emit('NEEDS_REFUND')" [attr.aria-label]="'Ver pedidos: Reembolsar'">{{ summary().ordersByStatus['NEEDS_REFUND'] ?? 0 }}</button></dd>
        </div>
      </dl>
      <dl class="rest">
        <div>
          <dt>Aguardando Pix</dt>
          <dd><button type="button" class="stat" (click)="show.emit('PENDING')" [attr.aria-label]="'Ver pedidos: Aguardando Pix'">{{ summary().ordersByStatus['PENDING'] ?? 0 }}</button></dd>
        </div>
        <div>
          <dt>Entregues</dt>
          <dd><button type="button" class="stat" (click)="show.emit('DELIVERED')" [attr.aria-label]="'Ver pedidos: Entregues'">{{ summary().ordersByStatus['DELIVERED'] ?? 0 }}</button></dd>
        </div>
        <div>
          <dt>Pix expirados</dt>
          <dd><button type="button" class="stat" (click)="show.emit('EXPIRED')" [attr.aria-label]="'Ver pedidos: Pix expirados'">{{ summary().ordersByStatus['EXPIRED'] ?? 0 }}</button></dd>
        </div>
        <div>
          <dt>Receita total</dt>
          <dd>{{ summary().revenueCents | brl }}</dd>
        </div>
        <div>
          <dt>Vendidos (total)</dt>
          <dd>{{ summary().unitsSold | coins }}</dd>
        </div>
      </dl>
    </section>
  `,
  styles: `
    .summary {
      display: grid;
      grid-template-columns: auto minmax(0, 1fr);
      border: 2px solid var(--black);
    }
    dl {
      display: flex;
      flex-wrap: wrap;
      margin: 0;
    }
    dl > div {
      display: flex;
      flex-direction: column;
      gap: 4px;
      padding: 12px 16px;
      min-width: 0;
    }
    .key {
      background: var(--black);
      color: var(--white);
    }
    .key > div + div {
      border-left: 1px solid var(--gray);
    }
    .rest > div {
      flex: 1 1 auto;
    }
    dt {
      font-size: 0.75rem;
      font-weight: 600;
      text-transform: uppercase;
      letter-spacing: 0.04em;
    }
    .rest dt {
      color: var(--gray);
    }
    dd {
      margin: 0;
      font-family: var(--condensed);
      font-variant-numeric: tabular-nums;
      white-space: nowrap;
    }
    .key dd {
      font-size: 2rem;
    }
    .rest dd {
      font-size: 1.25rem;
    }
    .stat {
      padding: 0;
      border: 0;
      background: none;
      color: inherit;
      font: inherit;
      text-decoration: underline;
      text-decoration-thickness: 1px;
      text-underline-offset: 4px;
    }
    .key .stat:focus-visible {
      outline-color: var(--white);
    }
    @media (max-width: 720px) {
      .summary {
        grid-template-columns: 1fr;
      }
    }
  `,
})
export class SummaryCards {
  readonly summary = input.required<Summary>();
  readonly show = output<OrderStatus>();
}
