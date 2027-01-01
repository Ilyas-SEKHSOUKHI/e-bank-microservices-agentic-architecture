import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.isAuthenticated()) {
    return true;
  }
  return router.createUrlTree(['/login']);
};

export const clientGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.hasRole('CLIENT')) {
    return true;
  }
  return auth.hasRole('CONSEILLER')
    ? router.createUrlTree(['/advisor/dashboard'])
    : router.createUrlTree(['/login']);
};

export const advisorGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.hasRole('CONSEILLER')) {
    return true;
  }
  return auth.hasRole('CLIENT')
    ? router.createUrlTree(['/client/accounts'])
    : router.createUrlTree(['/login']);
};
