import { Injectable, signal } from '@angular/core';
import Keycloak, { KeycloakTokenParsed } from 'keycloak-js';
import { UserRole, UserSession } from '../models/ebank.models';
import { environment } from '../../environments/environment';

/** Connexion OpenID Connect avec Keycloak (code d'autorisation + PKCE). Les jetons restent en mémoire. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly keycloak = new Keycloak(environment.keycloak);
  readonly currentUser = signal<UserSession | null>(null);

  /** Au démarrage : reprend la session Keycloak si elle existe, sinon affiche la page de connexion. */
  async init(): Promise<void> {
    try {
      await this.keycloak.init({ onLoad: 'check-sso', pkceMethod: 'S256', checkLoginIframe: false });
    } catch (e) {
      console.error('Keycloak injoignable', e);
    }
    this.currentUser.set(this.toSession(this.keycloak.tokenParsed));
  }

  login(): Promise<void> {
    return this.keycloak.login({ redirectUri: window.location.origin + '/' });
  }

  logout(): Promise<void> {
    return this.keycloak.logout({ redirectUri: window.location.origin + '/' });
  }

  /** Jeton d'accès, renouvelé s'il expire dans moins de 30 s. Session terminée : retour à Keycloak. */
  async token(): Promise<string> {
    try {
      await this.keycloak.updateToken(30);
    } catch (e) {
      await this.login();
      throw e;
    }
    return this.keycloak.token!;
  }

  isAuthenticated(): boolean {
    return this.currentUser() !== null;
  }

  hasRole(role: UserRole): boolean {
    return this.currentUser()?.role === role;
  }

  /** Sert uniquement à l'affichage : les microservices relisent rôle et client dans le jeton vérifié. */
  private toSession(token: KeycloakTokenParsed | undefined): UserSession | null {
    const roles: string[] = token?.['roles'] ?? [];
    const role = (['CONSEILLER', 'CLIENT'] as UserRole[]).find((r) => roles.includes(r));
    return token && role
      ? { role, customerId: token['customer_id'], name: token['name'] ?? '', email: this.keycloak.idTokenParsed?.['email'] ?? '' }
      : null;
  }
}
