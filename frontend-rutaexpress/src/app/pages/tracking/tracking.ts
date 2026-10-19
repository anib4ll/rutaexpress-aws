import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../environments/environment';

interface PublicTrackingResult {
  trackingCode: string;
  status: string;
  destinationRegion?: string;
  destinationCommune?: string;
  serviceType?: string;
  createdAt: string;
  timeline: Array<{ status: string; occurredAt: string }>;
}

@Component({
  selector: 'app-tracking',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './tracking.html',
  styleUrls: ['./tracking.css']
})
export class TrackingComponent implements OnInit {
  private http = inject(HttpClient);
  private route = inject(ActivatedRoute);
  private cdr = inject(ChangeDetectorRef);

  trackingCode = '';
  result: PublicTrackingResult | null = null;
  errorMessage = '';
  isLoading = false;

  ngOnInit(): void {
    const code = this.route.snapshot.queryParamMap.get('code');
    if (code) {
      this.trackingCode = code.toUpperCase();
      this.search();
    }
  }

  search(): void {
    const code = this.trackingCode.trim().toUpperCase();
    this.trackingCode = code;
    this.result = null;
    this.errorMessage = '';

    if (!/^RTX-[A-Z0-9]{8}$/.test(code)) {
      this.errorMessage = 'Ingresa un código con formato RTX-XXXXXXXX.';
      return;
    }

    this.isLoading = true;
    this.http.get<PublicTrackingResult>(
      `${environment.apiConfig.uri}/public/shipments/${encodeURIComponent(code)}`
    ).subscribe({
      next: (response) => {
        this.result = response;
        this.isLoading = false;
        this.cdr.detectChanges();
      },
      error: (error) => {
        this.isLoading = false;
        this.errorMessage = error.status === 404
          ? 'No encontramos un envío asociado a ese código.'
          : 'No fue posible consultar el seguimiento en este momento.';
        this.cdr.detectChanges();
      }
    });
  }
}
