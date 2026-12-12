import { HttpErrorResponse } from '@angular/common/http';
import {
  afterNextRender,
  Component,
  computed,
  DestroyRef,
  ElementRef,
  inject,
  Injector,
  signal,
  viewChild,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { retry, timer } from 'rxjs';
import { Order, Problem, StoreInfo } from '../../core/models';
import { clearPendingOrder, readPendingOrder, savePendingOrder } from '../../core/pending-order';
import { StoreApi } from '../../core/store-api';
import { Brand } from '../../shared/brand';
import { BrlPipe } from '../../shared/brl-pipe';
import { CoinsPipe, formatCoins } from '../../shared/coins-pipe';
import { ClosedScreen } from '../../shared/closed-screen';
import { PendingBanner } from '../../shared/pending-banner';

type State = 'loading' | 'closed' | 'offline' | 'open';
type Field = 'quantity' | 'email' | 'discord' | 'gameNick';

const LEGACY_BUYER_KEY = 'coinshop:buyer';
const OFFLINE_RETRY_MS = 15000;
const CLOSED_RETRY_MS = 60000;
const FIELDS: Field[] = ['quantity', 'email', 'discord', 'gameNick'];

@Component({
  selector: 'app-store-page',
  imports: [ReactiveFormsModule, Brand, BrlPipe, CoinsPipe, ClosedScreen, PendingBanner],
  templateUrl: './store-page.html',
  styleUrl: './store-page.css',
})
export class StorePage {
  private readonly api = inject(StoreApi);
  private readonly router = inject(Router);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly injector = inject(Injector);
  private readonly errorBox = viewChild<ElementRef<HTMLElement>>('errorBox');
  private retryTimer: ReturnType<typeof setTimeout> | undefined;

  protected readonly state = signal<State>('loading');
  protected readonly store = signal<StoreInfo | null>(null);
  protected readonly submitting = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly notice = signal<string | null>(null);
  protected readonly fieldErrors = signal<Record<string, string>>({});
  protected readonly pendingOrder = signal<Order | null>(null);
  protected readonly offlineMessage = signal('');

  protected readonly form = this.fb.group({
    quantity: [0, [Validators.required, Validators.min(1), Validators.pattern(/^\d+$/)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    discord: ['', [Validators.required, Validators.pattern(/^(?!.*\.\.)[A-Za-z0-9_.]{2,32}$/)]],
    gameNick: ['', [Validators.required, Validators.pattern(/^[\p{L}\p{N}_\-. ]{2,32}$/u)]],
  });

  private readonly quantityValue = toSignal(this.form.controls.quantity.valueChanges, { initialValue: 0 });

  protected readonly quantity = computed(() => Number(this.quantityValue()) || 0);

  protected readonly total = computed(() =>
    Math.ceil((this.quantity() * (this.store()?.priceCentsPerThousand ?? 0)) / 1000),
  );

  protected readonly quickPicks = computed(() => {
    const store = this.store();
    if (!store || store.stock < store.minQuantity) {
      return [];
    }
    const round = [500, 1000, 2000, 5000, 10000, 50000, 100000].filter(
      (value) => value > store.minQuantity && value < store.stock,
    );
    const middle = round.length > 2 ? [round[0], round[Math.floor(round.length / 2)]] : round;
    const values = [store.minQuantity, ...middle];
    const picks = values.map((value) => ({ value, label: formatCoins(value) }));
    if (store.stock !== store.minQuantity) {
      picks.push({ value: store.stock, label: `Máx. ${formatCoins(store.stock)}` });
    }
    return picks;
  });

  constructor() {
    try {
      localStorage.removeItem(LEGACY_BUYER_KEY);
    } catch {}
    inject(DestroyRef).onDestroy(() => clearTimeout(this.retryTimer));
    this.load();
    this.checkPendingOrder();
  }

  protected load(background = false): void {
    clearTimeout(this.retryTimer);
    if (!background) {
      this.state.set('loading');
    }
    this.api
      .getStore()
      .pipe(retry({ count: 1, delay: () => timer(800) }))
      .subscribe({
        next: (store) => {
          this.applyStore(store);
          this.scheduleRetry();
        },
        error: () => {
          this.showUnavailable();
          this.scheduleRetry();
        },
      });
  }

  private scheduleRetry(): void {
    const state = this.state();
    if (state === 'open') {
      return;
    }
    const delay = state === 'offline' ? OFFLINE_RETRY_MS : CLOSED_RETRY_MS;
    this.retryTimer = setTimeout(() => this.load(true), delay);
  }

  protected invalid(name: Field): boolean {
    const control = this.form.controls[name];
    return control.invalid && control.touched;
  }

  protected hasError(name: Field): boolean {
    return this.invalid(name) || !!this.fieldErrors()[name];
  }

  protected quantityError(): string | null {
    const store = this.store();
    const control = this.form.controls.quantity;
    if (this.fieldErrors()['quantity']) {
      return this.fieldErrors()['quantity'];
    }
    if (!store || !this.invalid('quantity')) {
      return null;
    }
    if (control.hasError('required')) {
      return 'Informe a quantidade.';
    }
    if (control.hasError('pattern')) {
      return 'Informe um número inteiro.';
    }
    if (control.hasError('min')) {
      return `O pedido mínimo é de ${formatCoins(store.minQuantity)}.`;
    }
    return `Só temos ${formatCoins(store.stock)} em estoque.`;
  }

  protected choose(value: number): void {
    const control = this.form.controls.quantity;
    control.setValue(value);
    control.markAsTouched();
  }

  protected normalize(name: 'email' | 'discord' | 'gameNick'): void {
    const control = this.form.controls[name];
    let value = control.value.trim();
    if (name === 'discord') {
      value = value.replace(/^@+/, '').replace(/#\d{4}$/, '');
    }
    control.setValue(value);
  }

  protected submit(): void {
    if (this.submitting()) {
      return;
    }
    (['email', 'discord', 'gameNick'] as const).forEach((name) => this.normalize(name));
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.focusFirstInvalid();
      return;
    }

    this.submitting.set(true);
    this.error.set(null);
    this.notice.set(null);
    this.fieldErrors.set({});
    this.api.checkout(this.form.getRawValue()).subscribe({
      next: (order) => {
        savePendingOrder(order);
        this.router.navigate(['/pedido', order.id]);
      },
      error: (response: HttpErrorResponse) => this.handleError(response),
    });
  }

  private checkPendingOrder(): void {
    const pending = readPendingOrder();
    if (!pending) {
      return;
    }
    this.api.getOrder(pending.id).subscribe({
      next: (order) => (order.status === 'PENDING' ? this.pendingOrder.set(order) : clearPendingOrder(order.id)),
      error: (response: HttpErrorResponse) => {
        if (response.status === 404 || response.status === 400) {
          clearPendingOrder(pending.id);
        }
      },
    });
  }

  private applyStore(store: StoreInfo): void {
    const firstLoad = this.store() === null;
    this.store.set(store);
    if (!store.open) {
      this.state.set('closed');
      return;
    }

    const quantity = this.form.controls.quantity;
    quantity.setValidators([
      Validators.required,
      Validators.min(store.minQuantity),
      Validators.max(store.stock),
      Validators.pattern(/^\d+$/),
    ]);

    const current = Number(quantity.value) || 0;
    if (firstLoad || current < store.minQuantity) {
      quantity.setValue(store.minQuantity);
    } else if (current > store.stock && store.stock >= store.minQuantity) {
      quantity.setValue(store.stock);
      this.notice.set(
        `Só restam ${formatCoins(store.stock)}. Ajustamos sua quantidade para ${formatCoins(store.stock)}; confira o total antes de pagar.`,
      );
    } else {
      quantity.updateValueAndValidity();
    }
    this.state.set('open');
  }

  private showUnavailable(): void {
    const offline = typeof navigator !== 'undefined' && !navigator.onLine;
    this.offlineMessage.set(
      offline
        ? 'Você está sem internet. Assim que a conexão voltar, a loja aparece aqui.'
        : 'Não conseguimos falar com a loja agora. Vamos tentar de novo em instantes.',
    );
    this.state.set('offline');
  }

  private handleError(response: HttpErrorResponse): void {
    this.submitting.set(false);
    const problem = response.error as Problem | null;

    if (response.status === 0 && !navigator.onLine) {
      this.showError('Sem conexão com a internet. Seus dados continuam aqui, tente de novo quando a conexão voltar.');
      return;
    }
    if (response.status === 0) {
      this.showError('Não conseguimos falar com a loja. Seus dados continuam aqui, tente de novo em instantes.');
      return;
    }
    if (problem?.code === 'STORE_CLOSED') {
      this.load(true);
      return;
    }
    if (problem?.errors) {
      this.fieldErrors.set(problem.errors);
    }
    this.showError(problem?.detail ?? 'Não conseguimos gerar o Pix. Seus dados continuam aqui, tente de novo.');
    if (problem?.code === 'INSUFFICIENT_STOCK') {
      this.api.getStore().subscribe({ next: (store) => this.applyStore(store) });
    }
  }

  private showError(message: string): void {
    this.error.set(message);
    afterNextRender(() => this.errorBox()?.nativeElement.focus(), { injector: this.injector });
  }

  private focusFirstInvalid(): void {
    const first = FIELDS.find((name) => this.form.controls[name].invalid);
    if (first) {
      afterNextRender(() => document.getElementById(first)?.focus(), { injector: this.injector });
    }
  }
}
