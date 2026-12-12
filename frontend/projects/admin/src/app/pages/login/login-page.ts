import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { Auth } from '../../core/auth';

@Component({
  selector: 'app-login-page',
  imports: [ReactiveFormsModule],
  template: `
    <main class="login">
      <form class="card" [formGroup]="form" (ngSubmit)="submit()">
        <h1>Admin</h1>
        @if (error()) {
          <p class="error" role="alert">{{ error() }}</p>
        } @else if (expired()) {
          <p class="error" role="status">Sua sessão expirou. Entre de novo para continuar.</p>
        }
        <div>
          <label for="username">Usuário</label>
          <input id="username" formControlName="username" autocomplete="username" />
        </div>
        <div>
          <label for="password">Senha</label>
          <input id="password" type="password" formControlName="password" autocomplete="current-password" />
        </div>
        <button type="submit" [disabled]="form.invalid || loading()">{{ loading() ? 'Entrando…' : 'Entrar' }}</button>
      </form>
    </main>
  `,
  styles: `
    .login {
      min-height: 100dvh;
      display: grid;
      place-items: center;
      padding: 20px;
    }
    form {
      width: 100%;
      max-width: 340px;
      display: flex;
      flex-direction: column;
      gap: 14px;
    }
  `,
})
export class LoginPage {
  private readonly auth = inject(Auth);
  private readonly router = inject(Router);

  protected readonly expired = signal(inject(ActivatedRoute).snapshot.queryParamMap.get('motivo') === 'expired');
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly form = inject(NonNullableFormBuilder).group({
    username: ['', Validators.required],
    password: ['', Validators.required],
  });

  protected submit(): void {
    const { username, password } = this.form.getRawValue();
    this.loading.set(true);
    this.error.set(null);
    this.auth.login(username, password).subscribe({
      next: () => this.router.navigate(['/']),
      error: (response: HttpErrorResponse) => {
        this.loading.set(false);
        this.expired.set(false);
        this.error.set(this.loginError(response));
      },
    });
  }

  private loginError(response: HttpErrorResponse): string {
    if (response.status === 0 || response.status >= 500) {
      return 'Não consegui falar com a API. Confira se o backend está rodando no seu PC e tente de novo.';
    }
    if (response.status === 401) {
      return 'Usuário ou senha incorretos.';
    }
    if (response.status === 429) {
      return response.error?.detail ?? 'Muitas tentativas. Espere um pouco e tente de novo.';
    }
    return response.error?.detail ?? 'Não foi possível entrar. Tente de novo.';
  }
}
