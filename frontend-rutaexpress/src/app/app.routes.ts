import { Routes } from '@angular/router';
import { MsalGuard } from '@azure/msal-angular';
import { ShipmentsComponent } from './pages/shipments/shipments';
import { HomeComponent } from './pages/home/home';
import { TrackingComponent } from './pages/tracking/tracking';

export const routes: Routes = [
  {
    path: '',
    component: HomeComponent,
    pathMatch: 'full'
  },
  {
    path: 'tracking',
    component: TrackingComponent
  },
  {
    path: 'shipments',
    component: ShipmentsComponent,
    canActivate: [MsalGuard]
  },
  {
    path: '**',
    redirectTo: ''
  }
];
