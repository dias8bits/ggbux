import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { AdminOrder, OrderStatus, Page, Settings, Summary } from './models';

@Injectable({ providedIn: 'root' })
export class AdminApi {
  private readonly http = inject(HttpClient);

  getSettings(): Observable<Settings> {
    return this.http.get<Settings>('/api/admin/settings');
  }

  updateSettings(settings: Settings): Observable<Settings> {
    return this.http.put<Settings>('/api/admin/settings', settings);
  }

  getSummary(): Observable<Summary> {
    return this.http.get<Summary>('/api/admin/summary');
  }

  getOrders(status: OrderStatus | null, page: number): Observable<Page<AdminOrder>> {
    let params = new HttpParams().set('page', page);
    if (status) {
      params = params.set('status', status);
    }
    return this.http.get<Page<AdminOrder>>('/api/admin/orders', { params });
  }

  markDelivered(id: string): Observable<AdminOrder> {
    return this.http.patch<AdminOrder>(`/api/admin/orders/${id}/delivered`, null);
  }
}
