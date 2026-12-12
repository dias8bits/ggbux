import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Auth } from './auth';

export const authGuard: CanActivateFn = () => {
  const auth = inject(Auth);
  if (auth.isAuthenticated()) {
    return true;
  }
  const queryParams = auth.expired ? { motivo: 'expired' } : {};
  auth.expired = false;
  return inject(Router).createUrlTree(['/login'], { queryParams });
};
