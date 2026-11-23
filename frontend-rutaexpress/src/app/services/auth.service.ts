import { Injectable, inject } from '@angular/core';
import { MsalService } from '@azure/msal-angular';
import { environment } from '../../environments/environment';
import { ApplicationRole } from '../security/application-roles';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private msalService = inject(MsalService);
  private roles: ApplicationRole[] = [];

  getAccount() {
    return this.msalService.instance.getActiveAccount();
  }

  getIdTokenClaims(): any {
    const account = this.getAccount();
    return account?.idTokenClaims || null;
  }

  getRoles(): ApplicationRole[] {
    if (this.roles.length > 0) {
      return [...this.roles];
    }

    const claims = this.getIdTokenClaims();
    if (claims?.roles && Array.isArray(claims.roles)) {
      return this.normalizeRoles(claims.roles);
    }
    return [];
  }

  hasRole(role: ApplicationRole): boolean {
    return this.getRoles().includes(role);
  }

  hasAnyRole(roles: ApplicationRole[]): boolean {
    const currentRoles = this.getRoles();
    return roles.some((role) => currentRoles.includes(role));
  }

  async refreshRoles(): Promise<ApplicationRole[]> {
    const account = this.getOrActivateAccount();
    if (!account) {
      this.roles = [];
      return [];
    }

    const idTokenRoles = this.normalizeRoles((account.idTokenClaims as any)?.roles);

    try {
      const accessToken = await this.getAccessToken();
      const accessTokenRoles = this.normalizeRoles(this.parseJwt(accessToken ?? '')?.roles);
      this.roles = accessTokenRoles.length > 0 ? accessTokenRoles : idTokenRoles;
    } catch {
      this.roles = idTokenRoles;
    }

    return [...this.roles];
  }

  async getAccessToken(): Promise<string | null> {
    const account = this.getOrActivateAccount();
    if (!account) {
      return null;
    }

    try {
      const response = await this.msalService.instance.acquireTokenSilent({
        account,
        scopes: environment.apiConfig.scopes
      });
      return response.accessToken;
    } catch {
      return null;
    }
  }

  private getOrActivateAccount() {
    let account = this.msalService.instance.getActiveAccount();
    if (!account) {
      const accounts = this.msalService.instance.getAllAccounts();
      account = accounts[0] ?? null;
      if (account) {
        this.msalService.instance.setActiveAccount(account);
      }
    }
    return account;
  }

  clearRoles(): void {
    this.roles = [];
  }

  private normalizeRoles(value: unknown): ApplicationRole[] {
    if (!Array.isArray(value)) {
      return [];
    }
    return value.filter((role): role is ApplicationRole => typeof role === 'string');
  }

  private parseJwt(token: string): any {
    try {
      const base64Url = token.split('.')[1];
      const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
      const jsonPayload = decodeURIComponent(
        atob(base64)
          .split('')
          .map((character) => `%${(`00${character.charCodeAt(0).toString(16)}`).slice(-2)}`)
          .join('')
      );
      return JSON.parse(jsonPayload);
    } catch {
      return null;
    }
  }
}
