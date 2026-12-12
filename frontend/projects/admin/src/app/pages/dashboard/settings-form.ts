import { Component, computed, effect, inject, input, output } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Settings } from '../../core/models';
import { BrlPipe } from '../../shared/brl-pipe';

const PRICE_PATTERN = /^\d{1,7}([.,]\d{1,2})?$/;

function toCents(value: string): number {
  return Math.round(Number(value.replace(',', '.')) * 100);
}

function toReais(cents: number): string {
  return (cents / 100).toFixed(2).replace('.', ',');
}

@Component({
  selector: 'app-settings-form',
  imports: [ReactiveFormsModule, BrlPipe],
  template: `
    <form [formGroup]="form" (ngSubmit)="submit()">
      <div class="grid">
        <div>
          <label for="stock">Estoque</label>
          <input id="stock" type="number" min="0" formControlName="stock" aria-describedby="stock-hint" />
          <small id="stock-hint" class="muted">O máximo que um comprador consegue pedir.</small>
        </div>
        <div>
          <label for="price">Preço a cada 1.000 (R$)</label>
          <input id="price" type="text" inputmode="decimal" formControlName="price" aria-describedby="price-hint" />
          <small id="price-hint" class="muted">
            @if (priceCents() > 0) {
              {{ priceCents() | brl }} a cada 1.000 · o pedido mínimo sai por {{ example() | brl }}
            } @else {
              Use reais com vírgula, ex.: 0,35
            }
          </small>
        </div>
        <div>
          <label for="min">Pedido mínimo</label>
          <input id="min" type="number" min="1" formControlName="minQuantity" aria-describedby="min-hint" />
          <small id="min-hint" class="muted">Abaixo disso a loja não aceita o pedido.</small>
        </div>
      </div>
      <div>
        <label for="message">Mensagem de loja fechada</label>
        <textarea id="message" rows="2" formControlName="closedMessage" aria-describedby="message-hint"></textarea>
        <small id="message-hint" class="muted">Aparece para o comprador quando a loja está fechada.</small>
      </div>
      <button type="submit" [disabled]="form.invalid || saving()">Salvar configurações</button>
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
      grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
      gap: 16px;
    }
    small {
      display: block;
      margin-top: 4px;
      font-size: 0.8rem;
      line-height: 1.4;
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
    price: ['0,01', [Validators.required, Validators.pattern(PRICE_PATTERN)]],
    minQuantity: [1, [Validators.required, Validators.min(1)]],
    closedMessage: ['', [Validators.required, Validators.maxLength(500)]],
  });

  private readonly price = toSignal(this.form.controls.price.valueChanges, { initialValue: '' });
  private readonly minQuantity = toSignal(this.form.controls.minQuantity.valueChanges, { initialValue: 1 });

  protected readonly priceCents = computed(() => {
    const value = this.price();
    return PRICE_PATTERN.test(value) ? toCents(value) : 0;
  });

  protected readonly example = computed(() => Math.ceil(((Number(this.minQuantity()) || 0) * this.priceCents()) / 1000));

  constructor() {
    effect(() => {
      const { priceCentsPerThousand, ...rest } = this.settings();
      if (this.form.pristine) {
        this.form.reset({ ...rest, price: toReais(priceCentsPerThousand) });
      }
    });
  }

  protected submit(): void {
    const { price, ...rest } = this.form.getRawValue();
    const priceCentsPerThousand = toCents(price);
    if (priceCentsPerThousand < 1) {
      this.form.controls.price.setErrors({ min: true });
      return;
    }
    this.form.markAsPristine();
    this.save.emit({ ...this.settings(), ...rest, priceCentsPerThousand });
  }
}
