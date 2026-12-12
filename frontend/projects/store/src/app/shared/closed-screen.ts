import { Component, DestroyRef, inject, input, output, signal } from '@angular/core';

const saoPauloDate = new Intl.DateTimeFormat('pt-BR', { timeZone: 'America/Sao_Paulo', dateStyle: 'full' });
const saoPauloTime = new Intl.DateTimeFormat('pt-BR', { timeZone: 'America/Sao_Paulo', timeStyle: 'medium' });

@Component({
  selector: 'app-closed-screen',
  template: `
    <section class="closed" role="status">
      <img src="logo.svg" alt="" />
      @if (title()) {
        <h2>{{ title() }}</h2>
        <p>{{ message() }}</p>
      } @else {
        @if (message()) {
          <p>{{ message() }}</p>
        }
        <time [attr.datetime]="iso()">{{ now() }}</time>
      }
      <button type="button" class="secondary" (click)="retry.emit()">Atualizar</button>
    </section>
  `,
  styles: `
    .closed {
      min-height: 70dvh;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      text-align: center;
      gap: 16px;
    }
    img {
      width: 96px;
      height: 96px;
    }
    h2 {
      font-size: 2.4rem;
    }
    p,
    time {
      max-width: 320px;
      line-height: 1.5;
      margin: 0;
    }
    time {
      max-width: 360px;
      font-family: ui-monospace, 'Cascadia Code', 'SF Mono', Menlo, Consolas, monospace;
      font-size: 1.1rem;
      font-weight: 400;
      line-height: 1.3;
      font-variant-numeric: tabular-nums;
    }
    button {
      max-width: 320px;
      margin-top: 8px;
    }
  `,
})
export class ClosedScreen {
  readonly title = input<string>();
  readonly message = input<string>();
  readonly retry = output<void>();

  protected readonly now = signal('');
  protected readonly iso = signal('');

  constructor() {
    const tick = () => {
      const date = new Date();
      this.now.set(`${saoPauloDate.format(date)} ${saoPauloTime.format(date)}`);
      this.iso.set(date.toISOString());
    };
    tick();
    const id = setInterval(tick, 1000);
    inject(DestroyRef).onDestroy(() => clearInterval(id));
  }
}
