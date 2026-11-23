import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { ApplicationRole } from './application-roles';

export const roleGuard: CanActivateFn = async (route) => {
  const authService = inject(AuthService);
  const router = inject(Router);
  const allowedRoles = (route.data?.['roles'] ?? []) as ApplicationRole[];
  const roles = await authService.refreshRoles();

  if (allowedRoles.some((role) => roles.includes(role))) {
    return true;
  }

  return router.createUrlTree(['/access-denied']);
};
