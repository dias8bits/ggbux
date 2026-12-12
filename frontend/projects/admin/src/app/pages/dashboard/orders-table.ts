import { DatePipe } from '@angular/common';
import { Component, input, output } from '@angular/core';
import { AdminOrder, ORDER_STATUSES, OrderStatus, Page } from '../../core/models';
import { BrlPipe } from '../../shared/brl-pipe';

@Component({
  selector: 'app-orders-table',
  imports: [BrlPipe, DatePipe],
  template: `
    <section class="card">
      <header>
        <h2>Pedidos</h2>
        <select [value]="status() ?? ''" (change)="statusChange.emit(asStatus($any($event.target).value))">
          <option value="">Todos</option>
          @for (option of statuses; track option) {
            <option [value]="option">{{ option }}</option>
          }
        </select>
      </header>

      <div class="scroll">
        <table>
          <thead>
            <tr>
              <th>Data</th>
              <th>Status</th>
              <th>Qtd.</th>
              <th>Valor</th>
              <th>Nick</th>
              <th>Discord</th>
              <th>E-mail</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            @for (order of page().content; track order.id) {
              <tr>
                <td>{{ order.createdAt | date: 'dd/MM HH:mm' }}</td>
                <td><span class="status">{{ order.status }}</span></td>
                <td>{{ order.quantity }}</td>
                <td>{{ order.amountCents | brl }}</td>
                <td>{{ order.gameNick }}</td>
                <td>{{ order.discord }}</td>
                <td>{{ order.email }}</td>
                <td>
                  @if (order.status === 'PAID') {
                    <button type="button" (click)="deliver.emit(order.id)">Marcar entregue</button>
                  }
                </td>
              </tr>
            } @empty {
              <tr>
                <td colspan="8" class="muted">Nenhum pedido.</td>
              </tr>
            }
          </tbody>
        </table>
      </div>

      <footer>
        <button type="button" class="secondary" [disabled]="page().page === 0" (click)="pageChange.emit(page().page - 1)">
          Anterior
        </button>
        <span>Página {{ page().page + 1 }} de {{ page().totalPages || 1 }} · {{ page().totalElements }} pedidos</span>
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
    .status {
      font-weight: 600;
      font-size: 0.75rem;
    }
  `,
})
export class OrdersTable {
  readonly page = input.required<Page<AdminOrder>>();
  readonly status = input<OrderStatus | null>(null);
  readonly statusChange = output<OrderStatus | null>();
  readonly pageChange = output<number>();
  readonly deliver = output<string>();

  protected readonly statuses = ORDER_STATUSES;

  protected asStatus(value: string): OrderStatus | null {
    return value ? (value as OrderStatus) : null;
  }
}
