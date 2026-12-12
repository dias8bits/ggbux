import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, DestroyRef, inject, input, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, EMPTY, interval, startWith, switchMap, takeWhile } from 'rxjs';
import { Order } from '../../core/models';
import { clearPendingOrder, savePendingOrder } from '../../core/pending-order';
import { StoreApi } from '../../core/store-api';
import { Brand } from '../../shared/brand';
import { BrlPipe } from '../../shared/brl-pipe';
import { CoinsPipe } from '../../shared/coins-pipe';

const POLL_INTERVAL_MS = 3000;

@Component({
  selector: 'app-order-page',
  imports: [Brand, BrlPipe, CoinsPipe, RouterLink],
  templateUrl: './order-page.html',
  styleUrl: './order-page.css',
})
export class OrderPage implements OnInit {
  readonly id = input.required<string>();

  private readonly api = inject(StoreApi);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly order = signal<Order | null>(null);
  protected readonly notFound = signal(false);
  protected readonly copied = signal(false);
  private readonly now = signal(Date.now());

  protected readonly remaining = computed(() => {
    const order = this.order();
    if (!order) {
      return 0;
    }
    return Math.max(0, Math.floor((Date.parse(order.expiresAt) - this.now()) / 1000));
  });

  protected readonly countdown = computed(() => {
    const seconds = this.remaining();
    return `${String(Math.floor(seconds / 60)).padStart(2, '0')}:${String(seconds % 60).padStart(2, '0')}`;
  });

  ngOnInit(): void {
    interval(POLL_INTERVAL_MS)
      .pipe(
        startWith(0),
        switchMap(() => this.api.getOrder(this.id()).pipe(catchError((error) => this.onPollError(error)))),
        takeWhile((order) => order.status === 'PENDING', true),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((order) => {
        this.order.set(order);
        if (order.status === 'PENDING') {
          savePendingOrder(order);
        } else {
          clearPendingOrder(order.id);
        }
      });

    interval(1000)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.now.set(Date.now()));
  }

  protected copy(code: string): void {
    navigator.clipboard.writeText(code).then(() => {
      this.copied.set(true);
      setTimeout(() => this.copied.set(false), 2000);
    });
  }

  private onPollError(error: HttpErrorResponse) {
    if (error.status === 404 || error.status === 400) {
      this.notFound.set(true);
    }
    return EMPTY;
  }
}
