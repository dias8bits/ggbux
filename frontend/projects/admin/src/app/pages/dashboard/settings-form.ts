import { Component, effect, inject, input, output } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Settings } from '../../core/models';
import { BrlPipe } from '../../shared/brl-pipe';

@Component({
  selector: 'app-settings-form',
  imports: [ReactiveFormsModule, BrlPipe],
  template: `
    <form class="card" [formGroup]="form" (ngSubmit)="submit()">
      <h2>Configurações</h2>
      <div class="grid">
        <div>
          <label for="stock">Estoque</label>
          <input id="stock" type="number" min="0" formControlName="stock" />
        </div>
        <div>
          <label for="price">Preço por unidade (centavos)</label>
          <input id="price" type="number" min="1" formControlName="priceCentsPerUnit" />
          <small class="muted">{{ price() | brl }} por unidade</small>
        </div>
        <div>
          <label for="min">Quantidade mínima</label>
          <input id="min" type="number" min="1" formControlName="minQuantity" />
        </div>
        <div>
          <label for="max">Quantidade máxima</label>
          <input id="max" type="number" min="1" formControlName="maxQuantity" />
        </div>
      </div>
      <div>
        <label for="message">Mensagem de loja fechada</label>
        <textarea id="message" rows="2" formControlName="closedMessage"></textarea>
      </div>
      <button type="submit" [disabled]="form.invalid || saving()">Salvar</button>
    </form>
  `,
  styles: `
    form {
      display: flex;
      flex-direction: column;
      gap: 14px;
    }
    .grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
      gap: 12px;
    }
    button {
      align-self: flex-start;
    }
  `,
})
export class SettingsForm {
  readonly settings = input.required<Settings>();
  readonly saving = input(false);
  readonly save = output<Settings>();

  protected readonly form = inject(NonNullableFormBuilder).group({
    stock: [0, [Validators.required, Validators.min(0)]],
    priceCentsPerUnit: [1, [Validators.required, Validators.min(1)]],
    minQuantity: [1, [Validators.required, Validators.min(1)]],
    maxQuantity: [1, [Validators.required, Validators.min(1)]],
    closedMessage: ['', [Validators.required, Validators.maxLength(500)]],
  });

  protected readonly price = toSignal(this.form.controls.priceCentsPerUnit.valueChanges, { initialValue: 0 });

  constructor() {
    effect(() => this.form.reset(this.settings()));
  }

  protected submit(): void {
    this.save.emit({ ...this.settings(), ...this.form.getRawValue() });
  }
}
