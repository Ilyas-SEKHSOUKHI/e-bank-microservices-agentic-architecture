import { Injectable, signal } from '@angular/core';
import { UserRole, UserSession } from '../models/ebank.models';
import { environment } from '../../environments/environment';

const STORAGE_KEY = 'ebank_user_session';

@Injectable({ providedIn: 'root' })
export class AuthService {
  readonly currentUser = signal<UserSession | null>(this.loadInitialSession());
  readonly keycloakConfig = environment.keycloak;

  readonly demoProfiles: UserSession[] = [
    { role: 'CLIENT', customerId: 1, name: 'Ilyas', email: 'Ilyas@gmail.com', authMode: 'DEMO' },
    { role: 'CLIENT', customerId: 2, name: 'Mohamed', email: 'Mohamed@gmail.com', authMode: 'DEMO' },
    { role: 'CLIENT', customerId: 3, name: 'Amira', email: 'Amira@gmail.com', authMode: 'DEMO' },
    { role: 'CONSEILLER', name: 'Conseiller E-Bank', email: 'conseiller@ebank.ma', authMode: 'DEMO' }
  ];

  loginAs(profile: UserSession): void {
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify(profile));
    this.currentUser.set(profile);
  }

  /**
   * Point d'entrée prêt pour OpenID Connect / Keycloak :
   * quand environment.keycloak.enabled = true, redirige vers le serveur Keycloak.
   */
  loginWithKeycloak(): string {
    const kc = environment.keycloak;
    const redirectUri = encodeURIComponent(window.location.origin + '/login');
    return `${kc.url}/realms/${kc.realm}/protocol/openid-connect/auth?client_id=${kc.clientId}&response_type=code&scope=openid%20profile%20email&redirect_uri=${redirectUri}`;
  }

  logout(): void {
    sessionStorage.removeItem(STORAGE_KEY);
    this.currentUser.set(null);
  }

  isAuthenticated(): boolean {
    return this.currentUser() !== null;
  }

  hasRole(role: UserRole): boolean {
    return this.currentUser()?.role === role;
  }

  private loadInitialSession(): UserSession | null {
    try {
      const raw = sessionStorage.getItem(STORAGE_KEY);
      return raw ? (JSON.parse(raw) as UserSession) : null;
    } catch {
      return null;
    }
  }
}
