import { Routes } from '@angular/router';
import { MsalGuard } from '@azure/msal-angular';
import { ShipmentsComponent } from './pages/shipments/shipments';
import { HomeComponent } from './pages/home/home';
import { TrackingComponent } from './pages/tracking/tracking';
import { AccessDeniedComponent } from './pages/access-denied/access-denied';
import { DeliveriesComponent } from './pages/deliveries/deliveries';
import { DashboardComponent } from './pages/dashboard/dashboard';
import { roleGuard } from './security/role.guard';
import { APPLICATION_ROLES } from './security/application-roles';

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
    canActivate: [MsalGuard, roleGuard],
    data: {
      roles: [APPLICATION_ROLES.admin, APPLICATION_ROLES.operator]
    }
  },
  {
    path: 'deliveries',
    component: DeliveriesComponent,
    canActivate: [MsalGuard, roleGuard],
    data: {
      roles: [APPLICATION_ROLES.courier]
    }
  },
  {
    path: 'dashboard',
    component: DashboardComponent,
    canActivate: [MsalGuard, roleGuard],
    data: {
      roles: [APPLICATION_ROLES.admin]
    }
  },
  {
    path: 'access-denied',
    component: AccessDeniedComponent
  },
  {
    path: '**',
    redirectTo: ''
  }
];
