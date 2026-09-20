import { Injectable, inject } from '@angular/core';
import { MsalService } from '@azure/msal-angular';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private msalService = inject(MsalService);

  getAccount() {
    return this.msalService.instance.getActiveAccount();
  }

  getIdTokenClaims(): any {
    const account = this.getAccount();
    return account?.idTokenClaims || null;
  }

  getRoles(): string[] {
    const claims = this.getIdTokenClaims();
    if (claims?.roles && Array.isArray(claims.roles)) {
      return claims.roles;
    }
    return [];
  }

  hasRole(role: string): boolean {
    return this.getRoles().includes(role);
  }
}