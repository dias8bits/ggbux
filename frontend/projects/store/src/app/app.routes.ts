import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', loadComponent: () => import('./pages/store/store-page').then((m) => m.StorePage) },
  { path: 'pedido/:id', loadComponent: () => import('./pages/order/order-page').then((m) => m.OrderPage) },
  { path: '**', redirectTo: '' },
];
