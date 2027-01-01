import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    @if (auth.currentUser(); as user) {
      <div class="layout">
        <aside class="sidebar">
          <div class="brand">
            <div class="brand-logo">EB</div>
            <div>
              <div class="brand-title">E-Bank</div>
              <div class="brand-sub">Microservices &amp; IA</div>
            </div>
          </div>

          <div class="user-card">
            <div class="user-name">{{ user.name }}</div>
            <div class="user-email">{{ user.email }}</div>
            <span class="role-pill" [class.role-advisor]="user.role === 'CONSEILLER'">
              {{ user.role }}@if (user.customerId) { · #{{ user.customerId }} }
            </span>
          </div>

          <nav class="nav">
            @if (user.role === 'CLIENT') {
              <div class="nav-section">Espace Client</div>
              <a routerLink="/client/accounts" routerLinkActive="active">Comptes &amp; Opérations</a>
              <a routerLink="/client/credits" routerLinkActive="active">Demandes de crédit</a>
              <a routerLink="/client/telegram" routerLinkActive="active">Liaison Telegram</a>
              <a routerLink="/client/statements" routerLinkActive="active">Relevés mensuels</a>
              <div class="nav-section">Assistant IA</div>
              <a routerLink="/chat" routerLinkActive="active">Chatbot E-Bank</a>
            } @else {
              <div class="nav-section">Espace Conseiller</div>
              <a routerLink="/advisor/dashboard" routerLinkActive="active">Tableau de bord</a>
              <a routerLink="/advisor/credits" routerLinkActive="active">Traitement crédits</a>
              <a routerLink="/advisor/customers" routerLinkActive="active">Clients &amp; Comptes</a>
              <a routerLink="/advisor/statements" routerLinkActive="active">Relevés (Spring Batch)</a>
              <a routerLink="/advisor/analytics" routerLinkActive="active">Analytics Temps Réel</a>
              <div class="nav-section">Assistant IA</div>
              <a routerLink="/chat" routerLinkActive="active">Chatbot E-Bank</a>
            }
          </nav>

          <button class="logout-btn" (click)="logout()">Changer de compte / Déconnexion</button>
        </aside>

        <main class="content">
          <router-outlet></router-outlet>
        </main>
      </div>
    } @else {
      <router-outlet></router-outlet>
    }
  `,
  styles: [`
    .layout { display: flex; min-height: 100vh; }
    .sidebar {
      width: 260px; flex-shrink: 0; background: var(--sidebar); color: #e2e8f0;
      display: flex; flex-direction: column; padding: 20px 16px;
    }
    .brand { display: flex; align-items: center; gap: 12px; padding-bottom: 18px; border-bottom: 1px solid #1e293b; }
    .brand-logo {
      width: 40px; height: 40px; border-radius: 10px; background: linear-gradient(135deg, #2563eb, #0ea5e9);
      display: flex; align-items: center; justify-content: center; font-weight: 800; color: #fff; font-size: 1rem;
    }
    .brand-title { font-size: 1.1rem; font-weight: 700; color: #fff; }
    .brand-sub { font-size: 0.75rem; color: #94a3b8; }
    .user-card { background: #1e293b; border-radius: 10px; padding: 12px; margin: 16px 0; }
    .user-name { font-weight: 600; color: #fff; font-size: 0.95rem; }
    .user-email { font-size: 0.78rem; color: #94a3b8; margin-bottom: 8px; }
    .role-pill {
      display: inline-block; font-size: 0.7rem; font-weight: 700; padding: 2px 9px;
      border-radius: 999px; background: #1d4ed8; color: #dbeafe;
    }
    .role-pill.role-advisor { background: #047857; color: #d1fae5; }
    .nav { display: flex; flex-direction: column; gap: 4px; flex: 1; }
    .nav-section {
      font-size: 0.7rem; text-transform: uppercase; letter-spacing: 0.06em;
      color: #64748b; font-weight: 700; margin: 12px 10px 4px;
    }
    .nav a {
      color: #cbd5e1; text-decoration: none; padding: 10px 12px; border-radius: 8px;
      font-size: 0.9rem; font-weight: 500; transition: all 0.15s ease;
    }
    .nav a:hover { background: var(--sidebar-hover); color: #fff; }
    .nav a.active { background: var(--primary); color: #fff; font-weight: 600; }
    .logout-btn {
      margin-top: 16px; background: transparent; color: #cbd5e1; border: 1px solid #334155;
      border-radius: 8px; padding: 9px 12px; font-size: 0.83rem; cursor: pointer;
    }
    .logout-btn:hover { background: #1e293b; color: #fff; }
    .content { flex: 1; padding: 28px 32px; max-width: 1320px; width: 100%; }
    @media (max-width: 820px) {
      .layout { flex-direction: column; }
      .sidebar { width: 100%; }
      .content { padding: 18px; }
    }
  `]
})
export class AppComponent {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  logout(): void {
    this.auth.logout();
    this.router.navigate(['/login']);
  }
}
