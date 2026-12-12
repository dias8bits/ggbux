import { Component, computed, input, output } from '@angular/core';
import { AdminOrder } from '../../core/models';
import { DeliveryState } from './delivery-state';

@Component({
  selector: 'app-deliver-action',
  host: { '[class.compact]': 'compact()' },
  template: `
    @switch (phase()) {
      @case ('scheduled') {
        <span class="note" role="status">{{ compact() ? 'Marcado' : 'Entregue para ' + order().gameNick }}</span>
        <button type="button" class="secondary" (click)="undo.emit(order().id)"
                [attr.aria-label]="'Desfazer entrega para ' + order().gameNick">Desfazer</button>
      }
      @case ('sending') {
        <button type="button" disabled aria-busy="true">Enviando…</button>
      }
      @case ('failed') {
        <span class="fail" role="alert" [title]="state().failed[order().id]">
          {{ compact() ? 'Falhou' : state().failed[order().id] }}
          @if (compact()) {
            <span class="sr-only">: {{ state().failed[order().id] }}</span>
          }
        </span>
        <button type="button" (click)="deliver.emit(order().id)"
                [attr.aria-label]="'Tentar de novo marcar entregue para ' + order().gameNick">Tentar de novo</button>
      }
      @default {
        <button type="button" (click)="deliver.emit(order().id)"
                [attr.aria-label]="'Marcar entregue para ' + order().gameNick">Marcar entregue</button>
      }
    }
  `,
  styles: `
    :host {
      display: inline-flex;
      align-items: center;
      justify-content: flex-end;
      flex-wrap: wrap;
      gap: 8px 12px;
    }
    .note,
    .fail {
      font-size: 0.85rem;
      font-weight: 600;
    }
    .fail {
      max-width: 260px;
    }
    .fail::before {
      content: '! ';
    }
    :host(.compact) {
      flex-wrap: nowrap;
      justify-content: flex-start;
    }
    :host(.compact) button {
      padding: 4px 10px;
      font-size: 0.85rem;
    }
    button[aria-busy='true'] {
      opacity: 1;
      cursor: progress;
    }
  `,
})
export class DeliverAction {
  readonly order = input.required<AdminOrder>();
  readonly state = input.required<DeliveryState>();
  readonly compact = input(false);
  readonly deliver = output<string>();
  readonly undo = output<string>();

  protected readonly phase = computed(() => {
    const id = this.order().id;
    const state = this.state();
    if (state.scheduled.includes(id)) return 'scheduled';
    if (state.sending.includes(id)) return 'sending';
    if (state.failed[id]) return 'failed';
    return 'idle';
  });
}
