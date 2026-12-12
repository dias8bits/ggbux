import { DatePipe } from '@angular/common';
import { Component, input, output } from '@angular/core';
import { AdminOrder, ORDER_STATUSES, OrderStatus, Page, STATUS_LABELS } from '../../core/models';
import { BrlPipe } from '../../shared/brl-pipe';
import { CoinsPipe } from '../../shared/coins-pipe';
import { DeliverAction } from './deliver-action';
import { DeliveryState } from './delivery-state';

@Component({
  selector: 'app-orders-table',
  imports: [BrlPipe, CoinsPipe, DatePipe, DeliverAction],
  template: `
    <section class="card" id="orders">
      <header>
        <h2>Todos os pedidos</h2>
        <select aria-label="Filtrar pedidos por status" [value]="status() ?? ''" (change)="statusChange.emit(asStatus($any($event.target).value))">
          <option value="">Todos os status</option>
          @for (option of statuses; track option) {
            <option [value]="option">{{ labels[option] }}</option>
          }
        </select>
      </header>

      <div class="scroll">
        <table>
          <thead>
            <tr>
              <th>User in game</th>
              <th>Status</th>
              <th class="num">Qtd.</th>
              <th class="num">Valor</th>
              <th>Data</th>
              <th>Discord</th>
              <th>E-mail</th>
              <th><span class="sr-only">Página do pedido</span></th>
              <th><span class="sr-only">Ação</span></th>
            </tr>
          </thead>
          <tbody>
            @for (order of page().content; track order.id) {
              <tr>
                <td class="nick" [title]="order.gameNick">{{ order.gameNick }}</td>
                <td><span class="status" [class.act]="order.status === 'PAID' || order.status === 'NEEDS_REFUND'">{{ labels[order.status] }}</span></td>
                <td class="num">{{ order.quantity | coins }}</td>
                <td class="num">{{ order.amountCents | brl }}</td>
                <td>{{ order.createdAt | date: 'dd/MM HH:mm' }}</td>
                <td class="clip" [title]="order.discord">{{ order.discord }}</td>
                <td class="clip" [title]="order.email">{{ order.email }}</td>
                <td><a [href]="order.orderUrl" target="_blank" rel="noopener">Abrir</a></td>
                <td>
                  @if (order.status === 'PAID') {
                    <app-deliver-action [compact]="true" [order]="order" [state]="state()" (deliver)="deliver.emit($event)" (undo)="undo.emit($event)" />
                  }
                </td>
              </tr>
            } @empty {
              <tr>
                <td colspan="9" class="muted">{{ status() ? 'Nenhum pedido com o status ' + labels[status()!] + '.' : 'Nenhum pedido ainda.' }}</td>
              </tr>
            }
          </tbody>
        </table>
      </div>

      <footer>
        <button type="button" class="secondary" [disabled]="page().page === 0" (click)="pageChange.emit(page().page - 1)">
          Anterior
        </button>
        <span>Página {{ page().page + 1 }} de {{ page().totalPages || 1 }} · {{ page().totalElements }} {{ page().totalElements === 1 ? 'pedido' : 'pedidos' }}</span>
        <button type="button" class="secondary" [disabled]="page().page + 1 >= page().totalPages"
                (click)="pageChange.emit(page().page + 1)">
          Próxima
        </button>
      </footer>
    </section>
  `,
  styles: `
    header,
    footer {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 12px;
    }
    header select {
      width: auto;
    }
    .scroll {
      overflow-x: auto;
      margin: 14px 0;
    }
    table {
      width: 100%;
      border-collapse: collapse;
      font-size: 0.9rem;
    }
    th,
    td {
      text-align: left;
      padding: 8px;
      border-bottom: 1px solid var(--line);
      white-space: nowrap;
    }
    th {
      border-bottom: 2px solid var(--black);
      text-transform: uppercase;
      font-size: 0.75rem;
    }
    .num {
      text-align: right;
      font-variant-numeric: tabular-nums;
    }
    .nick {
      font-weight: 600;
      max-width: 220px;
      overflow: hidden;
      text-overflow: ellipsis;
    }
    .clip {
      max-width: 180px;
      overflow: hidden;
      text-overflow: ellipsis;
    }
    .status {
      display: inline-block;
      padding: 2px 6px;
      border: 1px solid var(--black);
      font-weight: 600;
      font-size: 0.75rem;
    }
    .status.act {
      background: var(--black);
      color: var(--white);
    }
    td a {
      color: var(--black);
      font-weight: 600;
    }
  `,
})
export class OrdersTable {
  readonly page = input.required<Page<AdminOrder>>();
  readonly status = input<OrderStatus | null>(null);
  readonly statusChange = output<OrderStatus | null>();
  readonly pageChange = output<number>();
  readonly state = input.required<DeliveryState>();
  readonly deliver = output<string>();
  readonly undo = output<string>();

  protected readonly statuses = ORDER_STATUSES;
  protected readonly labels = STATUS_LABELS;

  protected asStatus(value: string): OrderStatus | null {
    return value ? (value as OrderStatus) : null;
  }
}
