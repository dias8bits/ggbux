import { HttpClient } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { LoginResponse } from './models';

const STORAGE_KEY = 'admin.session';

@Injectable({ providedIn: 'root' })
export class Auth {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly session = signal<LoginResponse | null>(this.restore());

  readonly token = computed(() => this.session()?.token ?? null);
  expired = false;

  isAuthenticated(): boolean {
    const session = this.session();
    if (session && Date.parse(session.expiresAt) > Date.now()) {
      return true;
    }
    if (session) {
      this.clear();
      this.expired = true;
    }
    return false;
  }

  login(username: string, password: string): Observable<LoginResponse> {
    return this.http.post<LoginResponse>('/api/admin/login', { username, password }).pipe(
      tap((session) => this.store(session)),
    );
  }

  changePassword(currentPassword: string, newPassword: string): Observable<LoginResponse> {
    return this.http
      .put<LoginResponse>('/api/admin/password', { currentPassword, newPassword })
      .pipe(tap((session) => this.store(session)));
  }

  logout(reason?: 'expired'): void {
    this.clear();
    this.router.navigate(['/login'], reason ? { queryParams: { motivo: reason } } : {});
  }

  private store(session: LoginResponse): void {
    this.session.set(session);
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify(session));
  }

  private clear(): void {
    this.session.set(null);
    sessionStorage.removeItem(STORAGE_KEY);
  }

  private restore(): LoginResponse | null {
    try {
      const raw = sessionStorage.getItem(STORAGE_KEY);
      return raw ? (JSON.parse(raw) as LoginResponse) : null;
    } catch {
      return null;
    }
  }
}
