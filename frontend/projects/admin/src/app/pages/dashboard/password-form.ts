import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { AbstractControl, NonNullableFormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { Auth } from '../../core/auth';

function matching(group: AbstractControl): ValidationErrors | null {
  const { newPassword, confirm } = group.value;
  return confirm && newPassword !== confirm ? { mismatch: true } : null;
}

@Component({
  selector: 'app-password-form',
  imports: [ReactiveFormsModule],
  template: `
    <form [formGroup]="form" (ngSubmit)="submit()">
      @if (message(); as message) {
        <p class="message" [class.error]="message.error" [attr.role]="message.error ? 'alert' : 'status'">{{ message.text }}</p>
      }
      <div>
        <label for="current-password">Senha atual</label>
        <input id="current-password" type="password" formControlName="currentPassword" autocomplete="current-password" />
      </div>
      <div>
        <label for="new-password">Nova senha</label>
        <input id="new-password" type="password" formControlName="newPassword" autocomplete="new-password" aria-describedby="new-password-hint" />
        <small id="new-password-hint" class="muted">Entre 12 e 64 caracteres. Todas as outras sessões serão encerradas.</small>
      </div>
      <div>
        <label for="confirm-password">Repita a nova senha</label>
        <input id="confirm-password" type="password" formControlName="confirm" autocomplete="new-password" />
        @if (form.hasError('mismatch')) {
          <small class="muted">As senhas não conferem.</small>
        }
      </div>
      <button type="submit" [disabled]="form.invalid || saving()">{{ saving() ? 'Trocando…' : 'Trocar senha' }}</button>
    </form>
  `,
  styles: `
    form {
      display: flex;
      flex-direction: column;
      gap: 14px;
      max-width: 420px;
    }
    small {
      display: block;
      margin-top: 4px;
    }
    .message {
      margin: 0;
    }
    button {
      align-self: flex-start;
    }
  `,
})
export class PasswordForm {
  private readonly auth = inject(Auth);

  protected readonly saving = signal(false);
  protected readonly message = signal<{ text: string; error: boolean } | null>(null);
  protected readonly form = inject(NonNullableFormBuilder).group(
    {
      currentPassword: ['', Validators.required],
      newPassword: ['', [Validators.required, Validators.minLength(12), Validators.maxLength(64)]],
      confirm: ['', Validators.required],
    },
    { validators: matching },
  );

  protected submit(): void {
    const { currentPassword, newPassword } = this.form.getRawValue();
    this.saving.set(true);
    this.message.set(null);
    this.auth.changePassword(currentPassword, newPassword).subscribe({
      next: () => {
        this.saving.set(false);
        this.form.reset();
        this.message.set({ text: 'Senha trocada. As outras sessões foram encerradas.', error: false });
      },
      error: (response: HttpErrorResponse) => {
        this.saving.set(false);
        this.message.set({ text: this.errorText(response), error: true });
      },
    });
  }

  private errorText(response: HttpErrorResponse): string {
    if (response.status === 0 || response.status >= 500) {
      return 'Sem resposta da API. A senha não foi trocada.';
    }
    if (response.status === 401) {
      return 'Senha atual incorreta.';
    }
    return response.error?.detail ?? 'Não foi possível trocar a senha.';
  }
}
