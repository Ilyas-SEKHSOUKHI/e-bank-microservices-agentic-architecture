import { Routes } from '@angular/router';
import { advisorGuard, authGuard, clientGuard, loginGuard } from './core/role.guards';
import { LoginComponent } from './pages/login/login.component';
import { ClientAccountsComponent } from './pages/client-accounts/client-accounts.component';
import { ClientCreditsComponent } from './pages/client-credits/client-credits.component';
import { ClientTelegramComponent } from './pages/client-telegram/client-telegram.component';
import { ClientStatementsComponent } from './pages/client-statements/client-statements.component';
import { AdvisorDashboardComponent } from './pages/advisor-dashboard/advisor-dashboard.component';
import { AdvisorCreditsComponent } from './pages/advisor-credits/advisor-credits.component';
import { AdvisorCustomersComponent } from './pages/advisor-customers/advisor-customers.component';
import { AdvisorStatementsComponent } from './pages/advisor-statements/advisor-statements.component';
import { AdvisorAnalyticsComponent } from './pages/advisor-analytics/advisor-analytics.component';
import { ChatbotComponent } from './pages/chatbot/chatbot.component';

export const routes: Routes = [
  { path: 'login', component: LoginComponent, canActivate: [loginGuard] },
  { path: 'client/accounts', component: ClientAccountsComponent, canActivate: [clientGuard] },
  { path: 'client/credits', component: ClientCreditsComponent, canActivate: [clientGuard] },
  { path: 'client/telegram', component: ClientTelegramComponent, canActivate: [clientGuard] },
  { path: 'client/statements', component: ClientStatementsComponent, canActivate: [clientGuard] },
  { path: 'advisor/dashboard', component: AdvisorDashboardComponent, canActivate: [advisorGuard] },
  { path: 'advisor/credits', component: AdvisorCreditsComponent, canActivate: [advisorGuard] },
  { path: 'advisor/customers', component: AdvisorCustomersComponent, canActivate: [advisorGuard] },
  { path: 'advisor/statements', component: AdvisorStatementsComponent, canActivate: [advisorGuard] },
  { path: 'advisor/analytics', component: AdvisorAnalyticsComponent, canActivate: [advisorGuard] },
  { path: 'chat', component: ChatbotComponent, canActivate: [authGuard] },
  { path: '', redirectTo: '/login', pathMatch: 'full' },
  { path: '**', redirectTo: '/login' }
];
