import { Component, input, output } from '@angular/core';

@Component({
  selector: 'app-closed-screen',
  template: `
    <section class="closed" role="status">
      <img src="logo.svg" alt="" />
      <h2>{{ title() }}</h2>
      <p>{{ message() }}</p>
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
    p {
      max-width: 320px;
      line-height: 1.5;
      margin: 0;
    }
    button {
      max-width: 320px;
      margin-top: 8px;
    }
  `,
})
export class ClosedScreen {
  readonly title = input('Loja fechada');
  readonly message = input.required<string>();
  readonly retry = output<void>();
}
