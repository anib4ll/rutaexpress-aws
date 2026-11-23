import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { MsalService, MsalBroadcastService } from '@azure/msal-angular';
import { AuthenticationResult, EventMessage, EventType, InteractionStatus } from '@azure/msal-browser';
import { filter } from 'rxjs/operators';
import { environment } from '../environments/environment';
import { AuthService } from './services/auth.service';
import { APPLICATION_ROLES } from './security/application-roles';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './app.html',
  styleUrls: ['./app.css']
})
export class AppComponent implements OnInit {
  private msalService = inject(MsalService);
  private msalBroadcastService = inject(MsalBroadcastService);
  private cdr = inject(ChangeDetectorRef);
  private authService = inject(AuthService);

  isLoggedIn = false;
  userName = '';
  profileName = '';
  canAccessShipments = false;
  canAccessDeliveries = false;
  canAccessDashboard = false;

  ngOnInit(): void {
    // 1. Escuchar cuando el estado de interacción vuelva a None para refrescar la cuenta
    this.msalBroadcastService.inProgress$
      .pipe(filter((status: InteractionStatus) => status === InteractionStatus.None))
      .subscribe(() => {
        this.checkLoginStatus();
      });

    // 2. Procesar la redirección de Azure AD al volver
    this.msalService.instance.handleRedirectPromise().then((result: AuthenticationResult | null) => {
      if (result && result.account) {
        this.msalService.instance.setActiveAccount(result.account);
      }
      this.checkLoginStatus();
    }).catch((err) => {
      console.error('Error procesando handleRedirectPromise:', err);
    });

    // 3. Capturar el evento de login exitoso
    this.msalBroadcastService.msalSubject$
      .pipe(filter((msg: EventMessage) => msg.eventType === EventType.LOGIN_SUCCESS))
      .subscribe((result: EventMessage) => {
        const payload = result.payload as AuthenticationResult;
        if (payload?.account) {
          this.msalService.instance.setActiveAccount(payload.account);
        }
        this.checkLoginStatus();
      });
  }

  async checkLoginStatus(): Promise<void> {
    const accounts = this.msalService.instance.getAllAccounts();
    if (accounts.length > 0 && !this.msalService.instance.getActiveAccount()) {
      this.msalService.instance.setActiveAccount(accounts[0]);
    }

    const activeAccount = this.msalService.instance.getActiveAccount();
    this.isLoggedIn = !!activeAccount;
    this.userName = activeAccount?.name || activeAccount?.username || '';

    if (this.isLoggedIn) {
      const roles = await this.authService.refreshRoles();
      this.canAccessShipments = roles.some((role) =>
        role === APPLICATION_ROLES.admin || role === APPLICATION_ROLES.operator);
      this.canAccessDeliveries = roles.includes(APPLICATION_ROLES.courier);
      this.canAccessDashboard = roles.includes(APPLICATION_ROLES.admin);
      this.profileName = roles.includes(APPLICATION_ROLES.admin)
        ? 'Administrador'
        : roles.includes(APPLICATION_ROLES.operator)
          ? 'Operador'
          : roles.includes(APPLICATION_ROLES.courier)
            ? 'Repartidor'
            : 'Sin perfil';
    } else {
      this.authService.clearRoles();
      this.canAccessShipments = false;
      this.canAccessDeliveries = false;
      this.canAccessDashboard = false;
      this.profileName = '';
    }
    this.cdr.detectChanges();
  }

  login(): void {
    this.msalService.loginRedirect({
      scopes: environment.apiConfig.scopes
    });
  }

  logout(): void {
    this.authService.clearRoles();
    this.msalService.logoutRedirect({
      postLogoutRedirectUri: window.location.origin
    });
  }
}
