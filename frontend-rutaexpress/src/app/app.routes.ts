import { Routes } from '@angular/router';
import { MsalGuard } from '@azure/msal-angular';
import { ShipmentsComponent } from './pages/shipments/shipments';
import { HomeComponent } from './pages/home/home';

export const routes: Routes = [
  {
    path: '',
    component: HomeComponent,
    pathMatch: 'full'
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