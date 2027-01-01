import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { AuthService } from './auth.service';
import { environment } from '../../environments/environment';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const user = auth.currentUser();

  if (!user || !req.url.startsWith(environment.gatewayUrl)) {
    return next(req);
  }

  const headers: Record<string, string> = {
    'X-User-Role': user.role
  };

  if (user.customerId !== undefined && user.customerId !== null) {
    headers['X-Customer-Id'] = String(user.customerId);
  }
  if (user.accessToken) {
    headers['Authorization'] = `Bearer ${user.accessToken}`;
  }

  return next(req.clone({ setHeaders: headers }));
};
