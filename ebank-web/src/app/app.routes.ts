import { Routes } from '@angular/router';
import { Beneficiaries } from './pages/beneficiaries/beneficiaries';
import { Chat } from './pages/chat/chat';
import { Transfers } from './pages/transfers/transfers';

export const routes: Routes = [
  { path: 'beneficiaries', component: Beneficiaries, title: 'Beneficiaires' },
  { path: 'transfers', component: Transfers, title: 'Virements' },
  { path: 'chat', component: Chat, title: 'Assistant' },
  { path: '', redirectTo: 'beneficiaries', pathMatch: 'full' },
];
