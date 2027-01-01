import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AuthService } from '../../core/auth.service';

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

        <button class="btn btn-primary login-btn" type="button" (click)="auth.login()">
          Se connecter avec Keycloak
        </button>

        <div class="profiles-grid">
          <div class="profile">
            <div class="profile-top">
              <span class="profile-name">Clients</span>
              <span class="badge badge-angular">CLIENT</span>
            </div>
            <div class="profile-desc">
              <code>ilyas</code>, <code>mohamed</code>, <code>amira</code> (mot de passe identique au nom) :
              comptes, crédits (Angular + Telegram), relevés PDF
            </div>
          </div>
          <div class="profile">
            <div class="profile-top">
              <span class="profile-name">Conseiller</span>
              <span class="badge badge-accepted">CONSEILLER</span>
            </div>
            <div class="profile-desc">
              <code>conseiller</code> / <code>conseiller</code> :
              tableau de bord, traitement des crédits, clients, Spring Batch, analytics temps réel
            </div>
          </div>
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
    .login-btn { width: 100%; justify-content: center; padding: 13px; font-size: 1rem; }
    .profile { background: #f8fafc; border: 1px solid #cbd5e1; border-radius: 12px; padding: 16px; }
    .profile-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; }
    .profile-name { font-weight: 700; font-size: 1rem; color: var(--text); }
    .profile-desc { font-size: 0.8rem; color: #475569; line-height: 1.4; }
  `]
})
export class LoginComponent {
  readonly auth = inject(AuthService);
}
