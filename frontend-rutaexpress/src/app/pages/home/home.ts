import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule, Router } from '@angular/router';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  templateUrl: './home.html',
  styleUrls: ['./home.css']
})
export class HomeComponent {
  private router = inject(Router);

  trackingInput = '';
  searchNotice = '';

  searchShipment(): void {
    const code = this.trackingInput.trim();
    if (!code) {
      this.searchNotice = 'Ingresa un código de tracking válido para buscar.';
      return;
    }
    this.router.navigate(['/shipments'], { queryParams: { search: code } });
  }

  filterByStatus(status: string): void {
    this.router.navigate(['/shipments'], { queryParams: { filter: status } });
  }
}