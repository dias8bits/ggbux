import { Component, input } from '@angular/core';

@Component({
  selector: 'app-closed-screen',
  template: `
    <section class="closed">
      <img src="logo.svg" alt="" />
      <h2>Loja fechada</h2>
      <p>{{ message() }}</p>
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
    }
  `,
})
export class ClosedScreen {
  readonly message = input.required<string>();
}
