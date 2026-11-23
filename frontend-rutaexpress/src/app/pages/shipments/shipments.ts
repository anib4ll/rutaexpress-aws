import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { ActivatedRoute, RouterModule } from '@angular/router';
import { MsalService } from '@azure/msal-angular';
import { environment } from '../../../environments/environment';
import { CHILE_REGIONS } from '../../data/chile-locations';
import { APPLICATION_ROLES } from '../../security/application-roles';

interface AddressValidationResponse {
  valid: boolean;
  formattedAddress: string | null;
  latitude: number | null;
  longitude: number | null;
  message: string;
}

interface StatusHistoryItem {
  id: number;
  previousStatus: string | null;
  currentStatus: string;
  changedBy: string;
  changedAt: string;
}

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
  courierEmails: Record<number, string> = {};
  assigningCourierId: number | null = null;
  errorMessage = '';
  newDescription = '';
  recipientName = '';
  recipientPhone = '';
  recipientEmail = '';
  readonly regions = CHILE_REGIONS;
  readonly country = 'Chile';
  selectedRegion = '';
  selectedCommune = '';
  street = '';
  streetNumber = '';
  addressReference = '';
  addressValidated = false;
  validatedAddress = '';
  addressValidationMessage = '';
  isValidatingAddress = false;
  packageType: 'DOCUMENTOS' | 'PAQUETE' | 'FRAGIL' | 'MUEBLES' = 'PAQUETE';
  weightKg: number | null = 1;
  serviceType: 'ESTANDAR' | 'EXPRESS' = 'ESTANDAR';
  isSubmitting = false;

  get canManageStatus(): boolean {
    return Array.isArray(this.idTokenClaims?.roles) &&
      this.idTokenClaims.roles.includes(APPLICATION_ROLES.admin);
  }

  get profileLabel(): string {
    return this.canManageStatus ? 'Administrador' : 'Operador';
  }

  get estimatedSubtotal(): number {
    const basePrices: Record<string, number> = {
      DOCUMENTOS: 3500,
      PAQUETE: 5500,
      FRAGIL: 7500,
      MUEBLES: 18000
    };
    const weight = Math.max(Number(this.weightKg) || 0, 0);
    const net = basePrices[this.packageType] + Math.max(weight - 1, 0) * 700;
    return Math.round(this.serviceType === 'EXPRESS' ? net * 1.4 : net);
  }

  get estimatedTax(): number {
    return Math.round(this.estimatedSubtotal * 0.19);
  }

  get estimatedTotal(): number {
    return this.estimatedSubtotal + this.estimatedTax;
  }

  get estimatedVehicle(): string {
    const weight = Number(this.weightKg) || 0;
    if (this.packageType === 'DOCUMENTOS' && weight <= 5) return 'Motocicleta';
    if (this.packageType !== 'MUEBLES' && weight <= 30) return 'Furgón';
    return 'Camión';
  }

  get communes(): string[] {
    return this.regions.find((region) => region.name === this.selectedRegion)?.communes ?? [];
  }

  get addressFieldsComplete(): boolean {
    return Boolean(
      this.selectedRegion && this.selectedCommune &&
      this.street.trim().length >= 3 && /^[0-9]{1,6}[A-Za-z]?$/.test(this.streetNumber.trim())
    );
  }

  get recipientFieldsValid(): boolean {
    return this.recipientName.trim().length >= 3 &&
      /^\+?[0-9 ]{8,16}$/.test(this.recipientPhone.trim()) &&
      /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(this.recipientEmail.trim());
  }

  onRegionChange(): void {
    this.selectedCommune = '';
    this.invalidateAddress();
  }

  invalidateAddress(): void {
    this.addressValidated = false;
    this.validatedAddress = '';
    this.addressValidationMessage = '';
  }

  // Filtros operativos
  currentFilter: 'TODOS' | 'CREADO' | 'EN_TRANSITO' | 'ENTREGADO' = 'TODOS';
  searchTerm = '';
  dateFrom = '';
  dateTo = '';
  filterRegion = '';
  filterCommune = '';
  filterPackageType = '';
  filterServiceType = '';

  get filterCommunes(): string[] {
    return this.regions.find((region) => region.name === this.filterRegion)?.communes ?? [];
  }

  get hasActiveFilters(): boolean {
    return Boolean(this.searchTerm || this.currentFilter !== 'TODOS' || this.dateFrom || this.dateTo ||
      this.filterRegion || this.filterCommune || this.filterPackageType || this.filterServiceType);
  }

  // Modal
  isModalOpen = false;
  pendingAction: PendingAction | null = null;
  isHistoryModalOpen = false;
  selectedTrackingCode = '';
  statusHistory: StatusHistoryItem[] = [];
  isLoadingHistory = false;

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
        item.senderEmail?.toLowerCase().includes(term) ||
        item.recipientName?.toLowerCase().includes(term) ||
        item.recipientEmail?.toLowerCase().includes(term) ||
        item.recipientPhone?.toLowerCase().includes(term);

      const createdAt = item.createdAt ? new Date(item.createdAt) : null;
      const from = this.dateFrom ? new Date(`${this.dateFrom}T00:00:00`) : null;
      const to = this.dateTo ? new Date(`${this.dateTo}T23:59:59.999`) : null;
      const matchDate = (!from || (createdAt && createdAt >= from)) &&
        (!to || (createdAt && createdAt <= to));
      const matchRegion = !this.filterRegion || item.destinationRegion === this.filterRegion;
      const matchCommune = !this.filterCommune || item.destinationCommune === this.filterCommune;
      const matchPackage = !this.filterPackageType || item.packageType === this.filterPackageType;
      const matchService = !this.filterServiceType || item.serviceType === this.filterServiceType;

      return matchFilter && matchSearch && matchDate && matchRegion && matchCommune &&
        matchPackage && matchService;
    });
  }

  countByStatus(status: string): number {
    return this.shipmentsData.filter((item) => item.status === status).length;
  }

  setFilter(status: 'TODOS' | 'CREADO' | 'EN_TRANSITO' | 'ENTREGADO'): void {
    this.currentFilter = status;
  }

  setFilterAndScroll(status: 'TODOS' | 'CREADO' | 'EN_TRANSITO' | 'ENTREGADO'): void {
    this.setFilter(status);
    this.cdr.detectChanges();
    setTimeout(() => document.getElementById('shipments-table')
      ?.scrollIntoView({ behavior: 'smooth', block: 'start' }), 0);
  }

  clearFilters(): void {
    this.currentFilter = 'TODOS';
    this.searchTerm = '';
    this.dateFrom = '';
    this.dateTo = '';
    this.filterRegion = '';
    this.filterCommune = '';
    this.filterPackageType = '';
    this.filterServiceType = '';
  }

  onFilterRegionChange(): void {
    this.filterCommune = '';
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
    if (!this.newDescription.trim() || !this.recipientFieldsValid ||
        !this.addressValidated || !this.weightKg ||
        this.weightKg < 0.1 || this.weightKg > 500 || this.isSubmitting) {
      this.errorMessage = 'Completa los datos del destinatario, del paquete y valida la dirección.';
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
      recipientName: this.recipientName.trim(),
      recipientPhone: this.recipientPhone.trim(),
      recipientEmail: this.recipientEmail.trim().toLowerCase(),
      country: this.country,
      region: this.selectedRegion,
      commune: this.selectedCommune,
      street: this.street.trim(),
      streetNumber: this.streetNumber.trim(),
      addressReference: this.addressReference.trim(),
      packageType: this.packageType,
      weightKg: this.weightKg,
      serviceType: this.serviceType,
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
        this.recipientName = '';
        this.recipientPhone = '';
        this.recipientEmail = '';
        this.selectedRegion = '';
        this.selectedCommune = '';
        this.street = '';
        this.streetNumber = '';
        this.addressReference = '';
        this.packageType = 'PAQUETE';
        this.weightKg = 1;
        this.serviceType = 'ESTANDAR';
        this.invalidateAddress();
        this.isSubmitting = false;
        this.errorMessage = '';
        this.fetchShipments();
      },
      error: (err) => {
        this.isSubmitting = false;
        if (err.status === 403) {
          this.errorMessage = 'Acceso denegado (403): Tu perfil no cuenta con permisos para ingresar encomiendas.';
        } else {
          this.errorMessage = `Error al registrar envío (${err.status}).`;
        }
        this.cdr.detectChanges();
      }
    });
  }

  async assignCourier(item: any): Promise<void> {
    if (!this.canManageStatus || this.assigningCourierId !== null) return;

    const courierEmail = (this.courierEmails[item.id] || item.assignedCourierEmail || '')
      .trim().toLowerCase();
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(courierEmail)) {
      this.errorMessage = 'Ingresa el correo válido de una cuenta con perfil Repartidor.';
      return;
    }

    const token = await this.getValidAccessToken();
    if (!token) {
      this.errorMessage = 'Sin credenciales válidas para asignar el repartidor.';
      return;
    }

    this.assigningCourierId = item.id;
    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
      'ngrok-skip-browser-warning': 'true'
    });

    this.http.patch<any>(
      `${environment.apiConfig.uri}/shipments/${item.id}/courier`,
      { courierEmail },
      { headers }
    ).subscribe({
      next: (updated) => {
        this.shipmentsData = this.shipmentsData.map((shipment) =>
          shipment.id === updated.id ? updated : shipment);
        this.courierEmails[item.id] = updated.assignedCourierEmail;
        this.assigningCourierId = null;
        this.errorMessage = '';
        this.cdr.detectChanges();
      },
      error: (error) => {
        this.assigningCourierId = null;
        this.errorMessage = error.error?.error ?? `No fue posible asignar el repartidor (${error.status}).`;
        this.cdr.detectChanges();
      }
    });
  }

  async validateAddress(): Promise<void> {
    if (!this.addressFieldsComplete || this.isValidatingAddress) {
      this.addressValidationMessage = 'Completa región, comuna, calle y un número válido.';
      return;
    }

    const token = await this.getValidAccessToken();
    if (!token) {
      this.errorMessage = 'Sin credenciales válidas para validar la dirección.';
      return;
    }

    this.isValidatingAddress = true;
    this.invalidateAddress();

    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
      'ngrok-skip-browser-warning': 'true'
    });
    const payload = {
      country: this.country,
      region: this.selectedRegion,
      commune: this.selectedCommune,
      street: this.street.trim(),
      streetNumber: this.streetNumber.trim(),
      addressReference: this.addressReference.trim()
    };

    this.http.post<AddressValidationResponse>(
      `${environment.apiConfig.uri}/shipments/validate-address`, payload, { headers }
    ).subscribe({
      next: (result) => {
        this.isValidatingAddress = false;
        this.addressValidated = result.valid;
        this.validatedAddress = result.formattedAddress ?? '';
        this.addressValidationMessage = result.message;
        this.errorMessage = '';
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.isValidatingAddress = false;
        this.addressValidated = false;
        this.addressValidationMessage = err.error?.detail ?? err.error?.message ?? 'No fue posible validar la dirección.';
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

  async openHistory(id: number, trackingCode: string): Promise<void> {
    const token = await this.getValidAccessToken();
    if (!token) {
      this.errorMessage = 'Sin credenciales válidas para consultar el historial.';
      return;
    }

    this.selectedTrackingCode = trackingCode;
    this.statusHistory = [];
    this.isLoadingHistory = true;
    this.isHistoryModalOpen = true;

    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
      'ngrok-skip-browser-warning': 'true'
    });
    this.http.get<StatusHistoryItem[]>(
      `${environment.apiConfig.uri}/shipments/${id}/history`, { headers }
    ).subscribe({
      next: (history) => {
        this.statusHistory = history;
        this.isLoadingHistory = false;
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.isLoadingHistory = false;
        this.isHistoryModalOpen = false;
        this.errorMessage = `No se pudo consultar el historial (${err.status}).`;
        this.cdr.detectChanges();
      }
    });
  }

  closeHistory(): void {
    this.isHistoryModalOpen = false;
    this.statusHistory = [];
    this.cdr.detectChanges();
  }
}
