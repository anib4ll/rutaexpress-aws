import { CommonModule } from '@angular/common';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { environment } from '../../../environments/environment';
import { AuthService } from '../../services/auth.service';

interface DistributionItem {
  label: string;
  count: number;
  registeredValue: number;
}

interface MonthlyTrend {
  period: string;
  label: string;
  count: number;
  registeredValue: number;
}

interface CourierPerformance {
  email: string;
  assigned: number;
  pending: number;
  inTransit: number;
  delivered: number;
  completionRate: number;
}

interface DashboardData {
  totalShipments: number;
  createdShipments: number;
  inTransitShipments: number;
  deliveredShipments: number;
  unassignedShipments: number;
  registeredServiceValue: number;
  deliveredServiceValue: number;
  averageTicket: number;
  deliveryRate: number;
  averageDeliveryHours: number;
  monthlyTrend: MonthlyTrend[];
  byRegion: DistributionItem[];
  byServiceType: DistributionItem[];
  courierPerformance: CourierPerformance[];
}

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './dashboard.html',
  styleUrls: ['./dashboard.css']
})
export class DashboardComponent implements OnInit {
  private http = inject(HttpClient);
  private authService = inject(AuthService);
  private cdr = inject(ChangeDetectorRef);

  dashboard: DashboardData | null = null;
  dateFrom = '';
  dateTo = '';
  loading = true;
  errorMessage = '';

  ngOnInit(): void {
    void this.loadDashboard();
  }

  async loadDashboard(): Promise<void> {
    if (this.dateFrom && this.dateTo && this.dateTo < this.dateFrom) {
      this.errorMessage = 'La fecha final no puede ser anterior a la fecha inicial.';
      this.cdr.detectChanges();
      return;
    }

    const token = await this.authService.getAccessToken();
    if (!token) {
      this.loading = false;
      this.errorMessage = 'No fue posible obtener la autorización de Azure.';
      this.cdr.detectChanges();
      return;
    }

    let params = new HttpParams();
    if (this.dateFrom) params = params.set('from', this.dateFrom);
    if (this.dateTo) params = params.set('to', this.dateTo);

    this.loading = true;
    this.errorMessage = '';
    this.cdr.detectChanges();

    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
      'ngrok-skip-browser-warning': 'true'
    });
    this.http.get<DashboardData>(`${environment.apiConfig.uri}/shipments/dashboard`, {
      headers,
      params
    }).subscribe({
      next: (dashboard) => {
        this.dashboard = dashboard;
        this.loading = false;
        this.cdr.detectChanges();
      },
      error: (error) => {
        this.loading = false;
        this.errorMessage = error.status === 403
          ? 'Este dashboard está disponible únicamente para administradores.'
          : error.error?.error ?? `No fue posible obtener los indicadores (${error.status}).`;
        this.cdr.detectChanges();
      }
    });
  }

  clearDates(): void {
    this.dateFrom = '';
    this.dateTo = '';
    void this.loadDashboard();
  }

  barWidth(count: number, items: DistributionItem[]): string {
    const maximum = Math.max(...items.map((item) => item.count), 1);
    return `${Math.max(6, count * 100 / maximum)}%`;
  }

  monthlyBarHeight(count: number, items: MonthlyTrend[]): string {
    if (count === 0) return '0%';
    const maximum = Math.max(...items.map((item) => item.count), 1);
    return `${Math.max(8, count * 100 / maximum)}%`;
  }

  statusDonut(data: DashboardData): string {
    if (data.totalShipments === 0) return '#e2e8f0';
    const createdEnd = data.createdShipments * 360 / data.totalShipments;
    const transitEnd = createdEnd + data.inTransitShipments * 360 / data.totalShipments;
    return `conic-gradient(
      #f59e0b 0deg ${createdEnd}deg,
      #3b82f6 ${createdEnd}deg ${transitEnd}deg,
      #22c55e ${transitEnd}deg 360deg
    )`;
  }
}
