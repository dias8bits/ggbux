import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { environment } from '../../../environments/environment';
import { Problem, StoreInfo } from '../../core/models';
import { StoreApi } from '../../core/store-api';
import { Brand } from '../../shared/brand';
import { BrlPipe } from '../../shared/brl-pipe';
import { ClosedScreen } from '../../shared/closed-screen';

type State = 'loading' | 'closed' | 'open';

@Component({
  selector: 'app-store-page',
  imports: [ReactiveFormsModule, Brand, BrlPipe, ClosedScreen],
  templateUrl: './store-page.html',
  styleUrl: './store-page.css',
})
export class StorePage {
  private readonly api = inject(StoreApi);
  private readonly router = inject(Router);
  private readonly fb = inject(NonNullableFormBuilder);

  protected readonly state = signal<State>('loading');
  protected readonly store = signal<StoreInfo | null>(null);
  protected readonly closedMessage = signal(environment.closedMessage);
  protected readonly submitting = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly fieldErrors = signal<Record<string, string>>({});

  protected readonly form = this.fb.group({
    quantity: [0, [Validators.required, Validators.min(1)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    discord: ['', [Validators.required, Validators.pattern(/^(?!.*\.\.)[A-Za-z0-9_.]{2,32}$/)]],
    gameNick: ['', [Validators.required, Validators.pattern(/^[\p{L}\p{N}_\-. ]{2,32}$/u)]],
  });

  private readonly quantity = toSignal(this.form.controls.quantity.valueChanges, { initialValue: 0 });

  protected readonly total = computed(() => {
    const quantity = Number(this.quantity()) || 0;
    return quantity * (this.store()?.priceCentsPerUnit ?? 0);
  });

  constructor() {
    this.api.getStore().subscribe({
      next: (store) => this.applyStore(store),
      error: () => this.state.set('closed'),
    });
  }

  protected invalid(name: keyof typeof this.form.controls): boolean {
    const control = this.form.controls[name];
    return control.invalid && (control.touched || control.dirty);
  }

  protected submit(): void {
    if (this.form.invalid || this.submitting()) {
      this.form.markAllAsTouched();
      return;
    }

    this.submitting.set(true);
    this.error.set(null);
    this.fieldErrors.set({});
    this.api.checkout(this.form.getRawValue()).subscribe({
      next: (order) => this.router.navigate(['/pedido', order.id]),
      error: (response: HttpErrorResponse) => this.handleError(response),
    });
  }

  private applyStore(store: StoreInfo): void {
    this.store.set(store);
    if (!store.open) {
      this.closedMessage.set(store.closedMessage || environment.closedMessage);
      this.state.set('closed');
      return;
    }

    const max = Math.min(store.maxQuantity, store.stock);
    const quantity = this.form.controls.quantity;
    quantity.setValidators([Validators.required, Validators.min(store.minQuantity), Validators.max(max)]);
    quantity.setValue(Math.min(store.minQuantity, max));
    this.state.set('open');
  }

  private handleError(response: HttpErrorResponse): void {
    this.submitting.set(false);
    const problem = response.error as Problem | null;

    if (response.status === 0 || problem?.code === 'STORE_CLOSED') {
      this.closedMessage.set(problem?.detail ?? environment.closedMessage);
      this.state.set('closed');
      return;
    }
    if (problem?.errors) {
      this.fieldErrors.set(problem.errors);
    }
    this.error.set(problem?.detail ?? 'Não foi possível criar o pedido, tente novamente.');
    if (problem?.code === 'INSUFFICIENT_STOCK') {
      this.api.getStore().subscribe({ next: (store) => this.applyStore(store) });
    }
  }
}
