import { CommonModule } from '@angular/common';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { AuthService } from '../../services/auth.service';
import { environment } from '../../../environments/environment';

interface Delivery {
  id: number;
  trackingCode: string;
  status: 'CREADO' | 'EN_TRANSITO' | 'ENTREGADO';
  description: string;
  recipientAddress: string;
  recipientName: string;
  recipientPhone: string;
  destinationRegion: string;
  destinationCommune: string;
  serviceType: string;
  assignedVehicle: string;
  courierAssignedAt: string;
  deliveredAt: string | null;
}

@Component({
  selector: 'app-deliveries',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './deliveries.html',
  styleUrls: ['./deliveries.css']
})
export class DeliveriesComponent implements OnInit {
  private http = inject(HttpClient);
  private authService = inject(AuthService);
  private cdr = inject(ChangeDetectorRef);

  deliveries: Delivery[] = [];
  loading = true;
  updatingId: number | null = null;
  errorMessage = '';

  ngOnInit(): void {
    void this.loadDeliveries();
  }

  countByStatus(status: Delivery['status']): number {
    return this.deliveries.filter((delivery) => delivery.status === status).length;
  }

  nextStatus(delivery: Delivery): Delivery['status'] | null {
    if (delivery.status === 'CREADO') return 'EN_TRANSITO';
    if (delivery.status === 'EN_TRANSITO') return 'ENTREGADO';
    return null;
  }

  nextActionLabel(delivery: Delivery): string {
    return delivery.status === 'CREADO' ? 'Iniciar reparto' : 'Confirmar entrega';
  }

  async loadDeliveries(): Promise<void> {
    const token = await this.authService.getAccessToken();
    if (!token) {
      this.loading = false;
      this.errorMessage = 'No fue posible obtener la autorización de Azure.';
      this.cdr.detectChanges();
      return;
    }

    this.loading = true;
    this.cdr.detectChanges();
    this.http.get<Delivery[]>(`${environment.apiConfig.uri}/shipments/deliveries/me`, {
      headers: this.authorizationHeaders(token)
    }).subscribe({
      next: (deliveries) => {
        this.deliveries = deliveries;
        this.loading = false;
        this.errorMessage = '';
        this.cdr.detectChanges();
      },
      error: (error) => {
        this.loading = false;
        this.errorMessage = error.status === 403
          ? 'Tu cuenta no posee el perfil de repartidor.'
          : `No fue posible consultar las entregas (${error.status}).`;
        this.cdr.detectChanges();
      }
    });
  }

  async updateStatus(delivery: Delivery): Promise<void> {
    const status = this.nextStatus(delivery);
    if (!status || this.updatingId !== null) return;

    const message = status === 'EN_TRANSITO'
      ? `¿Confirmas el inicio del reparto ${delivery.trackingCode}?`
      : `¿Confirmas que ${delivery.trackingCode} fue entregado al destinatario?`;
    if (!window.confirm(message)) return;

    const token = await this.authService.getAccessToken();
    if (!token) {
      this.errorMessage = 'No fue posible obtener la autorización de Azure.';
      this.cdr.detectChanges();
      return;
    }

    this.updatingId = delivery.id;
    this.cdr.detectChanges();
    this.http.patch<Delivery>(
      `${environment.apiConfig.uri}/shipments/deliveries/${delivery.id}/status`,
      { status },
      { headers: this.authorizationHeaders(token) }
    ).subscribe({
      next: (updated) => {
        this.deliveries = this.deliveries.map((item) => item.id === updated.id ? updated : item);
        this.updatingId = null;
        this.errorMessage = '';
        this.cdr.detectChanges();
      },
      error: (error) => {
        this.updatingId = null;
        this.errorMessage = error.error?.error ?? `No fue posible actualizar la entrega (${error.status}).`;
        this.cdr.detectChanges();
      }
    });
  }

  private authorizationHeaders(token: string): HttpHeaders {
    return new HttpHeaders({
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
      'ngrok-skip-browser-warning': 'true'
    });
  }
}
