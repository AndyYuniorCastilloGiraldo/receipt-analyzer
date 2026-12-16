import { Routes } from '@angular/router';
import { AuthPageComponent } from './auth-page.component';
import { AuthActionComponent } from './auth-action.component';

export const AUTH_ROUTES: Routes = [
  {
    path: 'verify-email',
    component: AuthActionComponent,
    data: { action: 'verify-email' }
  },
  {
    path: 'reset-password',
    component: AuthActionComponent,
    data: { action: 'reset-password' }
  },
  {
    path: '',
    component: AuthPageComponent
  }
];
