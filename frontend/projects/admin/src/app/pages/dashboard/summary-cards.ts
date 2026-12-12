import { Component, input } from '@angular/core';
import { Summary } from '../../core/models';
import { BrlPipe } from '../../shared/brl-pipe';

@Component({
  selector: 'app-summary-cards',
  imports: [BrlPipe],
  template: `
    <section class="cards">
      <div class="card">
        <span class="muted">Receita</span>
        <strong>{{ summary().revenueCents | brl }}</strong>
      </div>
      <div class="card">
        <span class="muted">Moedas vendidas</span>
        <strong>{{ summary().unitsSold }}</strong>
      </div>
      @for (entry of statuses; track entry) {
        <div class="card">
          <span class="muted">{{ entry }}</span>
          <strong>{{ summary().ordersByStatus[entry] ?? 0 }}</strong>
        </div>
      }
    </section>
  `,
  styles: `
    .cards {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
      gap: 12px;
    }
    .card {
      display: flex;
      flex-direction: column;
      gap: 6px;
    }
    span {
      font-size: 0.75rem;
      text-transform: uppercase;
    }
    strong {
      font-family: var(--condensed);
      font-size: 1.6rem;
    }
  `,
})
export class SummaryCards {
  readonly summary = input.required<Summary>();
  protected readonly statuses = ['PENDING', 'PAID', 'DELIVERED', 'EXPIRED', 'NEEDS_REFUND'] as const;
}
