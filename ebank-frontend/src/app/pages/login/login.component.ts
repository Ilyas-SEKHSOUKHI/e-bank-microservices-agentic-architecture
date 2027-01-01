import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { UserSession } from '../../models/ebank.models';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="login-page">
      <div class="login-card">
        <div class="login-header">
          <div class="logo">EB</div>
          <h1>Plateforme E-Bank</h1>
          <p>Architecture Microservices · Spring AI · MCP · Spring Batch · Keycloak OIDC</p>
        </div>

        <div class="alert alert-info">
          <strong>Sécurité prête pour Keycloak OIDC :</strong>
          realm <span class="mono">{{ auth.keycloakConfig.realm }}</span> ({{ auth.keycloakConfig.url }}).
          Sélectionnez un compte de démonstration ci-dessous (les droits <code>CLIENT</code> et <code>CONSEILLER</code> sont appliqués côté serveur).
        </div>

        <div class="profiles-grid">
          @for (profile of auth.demoProfiles; track profile.email) {
            <button class="profile-btn" (click)="selectProfile(profile)">
              <div class="profile-top">
                <span class="profile-name">{{ profile.name }}</span>
                <span class="badge" [class.badge-accepted]="profile.role === 'CONSEILLER'" [class.badge-angular]="profile.role === 'CLIENT'">
                  {{ profile.role }}
                </span>
              </div>
              <div class="profile-email">{{ profile.email }}</div>
              <div class="profile-desc">
                @if (profile.role === 'CLIENT') {
                  Comptes, dépôt crédit (Angular + Telegram), relevés PDF — Client ID #{{ profile.customerId }}
                } @else {
                  Tableau de bord, traitement crédits, clients, job Spring Batch &amp; analytics temps réel
                }
              </div>
            </button>
          }
        </div>

        <div class="oidc-footer">
          <a class="btn btn-outline" [href]="auth.loginWithKeycloak()" target="_blank" rel="noopener">
            Connexion Keycloak OpenID Connect ({{ auth.keycloakConfig.realm }})
          </a>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .login-page {
      min-height: 100vh; display: flex; align-items: center; justify-content: center;
      padding: 24px; background: linear-gradient(135deg, #0f172a 0%, #1e3a8a 100%);
    }
    .login-card {
      background: #fff; border-radius: 16px; padding: 32px; max-width: 720px; width: 100%;
      box-shadow: 0 20px 50px rgba(0, 0, 0, 0.25);
    }
    .login-header { text-align: center; margin-bottom: 22px; }
    .logo {
      width: 54px; height: 54px; border-radius: 14px; margin: 0 auto 12px;
      background: linear-gradient(135deg, #2563eb, #0ea5e9); color: #fff;
      display: flex; align-items: center; justify-content: center; font-weight: 800; font-size: 1.3rem;
    }
    .login-header h1 { margin: 0; font-size: 1.6rem; }
    .login-header p { margin: 6px 0 0; color: var(--muted); font-size: 0.9rem; }
    .profiles-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(260px, 1fr)); gap: 14px; margin: 18px 0; }
    .profile-btn {
      text-align: left; background: #f8fafc; border: 1px solid #cbd5e1; border-radius: 12px;
      padding: 16px; cursor: pointer; transition: all 0.15s ease;
    }
    .profile-btn:hover { border-color: var(--primary); background: #eff6ff; transform: translateY(-2px); }
    .profile-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; }
    .profile-name { font-weight: 700; font-size: 1rem; color: var(--text); }
    .profile-email { font-size: 0.82rem; color: var(--muted); margin-bottom: 8px; }
    .profile-desc { font-size: 0.8rem; color: #475569; line-height: 1.4; }
    .oidc-footer { text-align: center; margin-top: 16px; padding-top: 14px; border-top: 1px solid var(--border); }
  `]
})
export class LoginComponent {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  selectProfile(profile: UserSession): void {
    this.auth.loginAs(profile);
    if (profile.role === 'CONSEILLER') {
      this.router.navigate(['/advisor/dashboard']);
    } else {
      this.router.navigate(['/client/accounts']);
    }
  }
}
