import { Component } from '@angular/core';
import { environment } from '../../environments/environment';

@Component({
  selector: 'app-brand',
  template: `
    <header class="brand">
      <h1><img src="logo.svg" [alt]="name" /></h1>
    </header>
  `,
})
export class Brand {
  protected readonly name = environment.storeName;
}
