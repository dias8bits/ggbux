import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Order } from '../core/models';
import { BrlPipe } from './brl-pipe';
import { CoinsPipe } from './coins-pipe';

@Component({
  selector: 'app-pending-banner',
  imports: [RouterLink, BrlPipe, CoinsPipe],
  template: `
    <section class="pending" role="status">
      <p>
        <strong>Você tem um pagamento em andamento</strong>
        <span>{{ order().quantity | coins }} · {{ order().amountCents | brl }}</span>
      </p>
      <a class="button" [routerLink]="['/pedido', order().id]">Voltar ao Pix</a>
    </section>
  `,
  styles: `
    .pending {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      padding: 14px 16px;
      margin-bottom: 24px;
      background: var(--black);
      color: var(--white);
    }
    p {
      margin: 0;
      display: flex;
      flex-direction: column;
      gap: 2px;
    }
    span {
      font-size: 0.9rem;
      opacity: 0.85;
    }
    .button {
      padding: 10px 16px;
      background: var(--white);
      color: var(--black);
      font-weight: 600;
      text-decoration: none;
      white-space: nowrap;
    }
    .button:focus-visible {
      outline: 3px solid var(--white);
      outline-offset: 2px;
    }
  `,
})
export class PendingBanner {
  readonly order = input.required<Order>();
}
