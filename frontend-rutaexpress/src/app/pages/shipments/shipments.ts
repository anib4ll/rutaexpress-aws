import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { ActivatedRoute, RouterModule } from '@angular/router';
import { MsalService } from '@azure/msal-angular';
import { environment } from '../../../environments/environment';

interface PendingAction {
  id: number;
  status: string;
  title: string;
  message: string;
  confirmBtnText: string;
  confirmBtnColor: string;
}

@Component({
  selector: 'app-shipments',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  templateUrl: './shipments.html',
  styleUrls: ['./shipments.css']
})
export class ShipmentsComponent implements OnInit {
  private http = inject(HttpClient);
  private msalService = inject(MsalService);
  private cdr = inject(ChangeDetectorRef);
  private route = inject(ActivatedRoute);

  idTokenClaims: any = null;
  shipmentsData: any[] = [];
  errorMessage = '';
  newDescription = '';
  newRecipientAddress = '';
  isSubmitting = false;

  // Filtros operativos
  currentFilter: 'TODOS' | 'CREADO' | 'EN_TRANSITO' | 'ENTREGADO' = 'TODOS';
  searchTerm = '';

  // Modal
  isModalOpen = false;
  pendingAction: PendingAction | null = null;

  ngOnInit(): void {
    this.route.queryParams.subscribe((params) => {
      if (params['filter']) {
        this.currentFilter = params['filter'];
      }
      if (params['search']) {
        this.searchTerm = params['search'];
      }
    });
    this.initFlow();
  }

  // Lista filtrada reactivamente
  get filteredShipments(): any[] {
    return this.shipmentsData.filter((item) => {
      const matchFilter = this.currentFilter === 'TODOS' || item.status === this.currentFilter;
      const term = this.searchTerm.toLowerCase().trim();
      const matchSearch =
        !term ||
        item.trackingCode?.toLowerCase().includes(term) ||
        item.description?.toLowerCase().includes(term) ||
        item.senderEmail?.toLowerCase().includes(term);

      return matchFilter && matchSearch;
    });
  }

  countByStatus(status: string): number {
    return this.shipmentsData.filter((item) => item.status === status).length;
  }

  setFilter(status: 'TODOS' | 'CREADO' | 'EN_TRANSITO' | 'ENTREGADO'): void {
    this.currentFilter = status;
  }

  clearFilters(): void {
    this.currentFilter = 'TODOS';
    this.searchTerm = '';
  }

  private parseJwt(token: string): any {
    try {
      const base64Url = token.split('.')[1];
      const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
      const jsonPayload = decodeURIComponent(
        atob(base64)
          .split('')
          .map((c) => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
          .join('')
      );
      return JSON.parse(jsonPayload);
    } catch {
      return null;
    }
  }

  private async getValidAccessToken(): Promise<string | null> {
    let account = this.msalService.instance.getActiveAccount();
    if (!account) {
      const accounts = this.msalService.instance.getAllAccounts();
      if (accounts.length > 0) {
        account = accounts[0];
        this.msalService.instance.setActiveAccount(account);
      }
    }

    if (!account) return null;

    try {
      const response = await this.msalService.instance.acquireTokenSilent({
        scopes: environment.apiConfig.scopes,
        account: account
      });
      return response.accessToken;
    } catch {
      try {
        const responsePopup = await this.msalService.instance.acquireTokenPopup({
          scopes: environment.apiConfig.scopes
        });
        return responsePopup.accessToken;
      } catch {
        return null;
      }
    }
  }

  async initFlow(): Promise<void> {
    const account = this.msalService.instance.getActiveAccount();
    if (account) {
      this.idTokenClaims = { ...account.idTokenClaims };
    }

    const token = await this.getValidAccessToken();
    if (token) {
      const payload = this.parseJwt(token);
      if (payload?.roles) {
        this.idTokenClaims = { ...this.idTokenClaims, roles: payload.roles };
      }
      this.cdr.detectChanges();
      await this.fetchShipments();
    } else {
      this.errorMessage = 'No se pudo obtener el token de autorización de Azure AD.';
      this.cdr.detectChanges();
    }
  }

  async fetchShipments(): Promise<void> {
    const token = await this.getValidAccessToken();
    if (!token) return;

    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
      'ngrok-skip-browser-warning': 'true'
    });

    this.http.get<any[]>(`${environment.apiConfig.uri}/shipments`, { headers }).subscribe({
      next: (res) => {
        this.shipmentsData = res;
        this.errorMessage = '';
        this.cdr.detectChanges();
      },
      error: (err) => {
        if (err.status === 403) {
          this.errorMessage = 'Acceso denegado (403): Tu cuenta no posee permisos para ver el listado de envíos.';
        } else if (err.status === 401) {
          this.errorMessage = 'Sesión no autorizada (401): El token de acceso ha expirado o no es válido.';
        } else {
          this.errorMessage = `Error al obtener la lista de envíos (${err.status}).`;
        }
        this.cdr.detectChanges();
      }
    });
  }

  async createShipment(): Promise<void> {
    if (!this.newDescription.trim() || !this.newRecipientAddress.trim() || this.isSubmitting) {
      this.errorMessage = 'Completa la descripción y la dirección de destino.';
      return;
    }

    const token = await this.getValidAccessToken();
    if (!token) {
      this.errorMessage = 'Sin credenciales válidas para crear envíos.';
      return;
    }

    this.isSubmitting = true;
    const newShipment = {
      description: this.newDescription.trim(),
      recipientAddress: this.newRecipientAddress.trim(),
      status: 'CREADO'
    };

    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
      'ngrok-skip-browser-warning': 'true'
    });

    this.http.post(`${environment.apiConfig.uri}/shipments`, newShipment, { headers }).subscribe({
      next: () => {
        this.newDescription = '';
        this.newRecipientAddress = '';
        this.isSubmitting = false;
        this.errorMessage = '';
        this.fetchShipments();
      },
      error: (err) => {
        this.isSubmitting = false;
        if (err.status === 403) {
          this.errorMessage = 'Acceso denegado (403): Tu perfil de operador no cuenta con el rol Shipment.Admin para ingresar encomiendas.';
        } else {
          this.errorMessage = `Error al registrar envío (${err.status}).`;
        }
        this.cdr.detectChanges();
      }
    });
  }

  openStatusModal(id: number, status: string): void {
    if (status === 'EN_TRANSITO') {
      this.pendingAction = {
        id,
        status,
        title: 'Confirmar Despacho a Ruta',
        message: '¿Confirmas que el paquete ha salido de bodega central y se encuentra en ruta?',
        confirmBtnText: 'Despachar Móvil',
        confirmBtnColor: '#eab308'
      };
    } else if (status === 'ENTREGADO') {
      this.pendingAction = {
        id,
        status,
        title: 'Certificar Entrega en Destino',
        message: '¿Confirmas la recepción conforme en el destino? El registro quedará sellado de forma inmutable.',
        confirmBtnText: 'Certificar Entrega',
        confirmBtnColor: '#22c55e'
      };
    } else if (status === 'CREADO') {
      this.pendingAction = {
        id,
        status,
        title: 'Reversión a Bodega Central',
        message: '¿Deseas devolver este paquete a estado de bodega (CREADO) por incidencia de transporte?',
        confirmBtnText: 'Revertir a Bodega',
        confirmBtnColor: '#64748b'
      };
    }
    this.isModalOpen = true;
    this.cdr.detectChanges();
  }

  closeModal(): void {
    this.isModalOpen = false;
    this.pendingAction = null;
    this.cdr.detectChanges();
  }

  async confirmStatusChange(): Promise<void> {
    if (!this.pendingAction) return;

    const { id, status } = this.pendingAction;
    this.closeModal();

    const token = await this.getValidAccessToken();
    if (!token) {
      this.errorMessage = 'Sin credenciales válidas para actualizar el envío.';
      return;
    }

    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
      'ngrok-skip-browser-warning': 'true'
    });

    this.http.patch(`${environment.apiConfig.uri}/shipments/${id}/status`, { status }, { headers }).subscribe({
      next: () => {
        this.errorMessage = '';
        this.fetchShipments();
      },
      error: (err) => {
        if (err.status === 403) {
          this.errorMessage = 'Acceso denegado (403): Tu perfil no posee permisos para modificar estados de despacho.';
        } else {
          this.errorMessage = `Error al actualizar estado (${err.status}).`;
        }
        this.cdr.detectChanges();
      }
    });
  }
}
