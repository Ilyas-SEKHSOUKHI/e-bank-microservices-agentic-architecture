import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { EbankApiService } from '../../core/ebank-api.service';
import { AuthService } from '../../core/auth.service';
import { CreditRequest } from '../../models/ebank.models';

@Component({
  selector: 'app-client-credits',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page-header">
      <div>
        <h1>Mes Demandes de Crédit</h1>
        <p>Déposez depuis Angular ou Telegram — toutes vos demandes validées apparaissent ici</p>
      </div>
      <button class="btn btn-outline" (click)="loadCredits()">Actualiser</button>
    </div>

    @if (errorMsg) { <div class="alert alert-error">{{ errorMsg }}</div> }
    @if (createdCredit) {
      <div class="alert alert-success">
        Demande enregistrée avec succès ! Référence : <strong class="mono">{{ createdCredit.reference }}</strong> — Statut : <strong>{{ createdCredit.status }}</strong>.
      </div>
    }

    <div class="card">
      <h2>Déposer une nouvelle demande de crédit (Canal Angular)</h2>
      @if (!confirmStep) {
        <form class="form-grid" (ngSubmit)="openRecap()">
          <div class="field">
            <label>Montant souhaité (MAD)</label>
            <input type="number" min="1000" step="500" [(ngModel)]="amount" name="amount" required>
          </div>
          <div class="field">
            <label>Durée (en mois)</label>
            <input type="number" min="1" max="360" [(ngModel)]="duration" name="duration" required>
          </div>
          <div class="field">
            <label>Type de crédit</label>
            <select [(ngModel)]="creditType" name="creditType">
              <option value="CREDIT_CONSOMMATION">Crédit Consommation</option>
              <option value="CREDIT_AUTO">Crédit Auto</option>
              <option value="CREDIT_IMMOBILIER">Crédit Immobilier</option>
            </select>
          </div>
          <div>
            <button class="btn btn-primary" type="submit">Vérifier &amp; Continuer</button>
          </div>
        </form>
      } @else {
        <div class="alert alert-warning">
          <strong>Récapitulatif avant dépôt :</strong>
          Montant : <strong>{{ amount | number:'1.2-2' }} MAD</strong> ·
          Durée : <strong>{{ duration }} mois</strong> ·
          Type : <strong>{{ creditType }}</strong>.
          Confirmez-vous le dépôt de cette demande ?
        </div>
        <div style="display:flex; gap:10px;">
          <button class="btn btn-success" (click)="confirmDeposit()" [disabled]="submitting">
            {{ submitting ? 'Envoi...' : 'Confirmer le dépôt' }}
          </button>
          <button class="btn btn-outline" (click)="confirmStep = false" [disabled]="submitting">
            Modifier / Annuler
          </button>
        </div>
      }
    </div>

    <div class="card">
      <h2>Historique de mes demandes ({{ credits.length }})</h2>
      @if (credits.length === 0) {
        <div class="empty-state">Aucune demande de crédit enregistrée pour votre compte.</div>
      } @else {
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Référence</th>
                <th>Canal</th>
                <th>Type</th>
                <th>Montant</th>
                <th>Durée</th>
                <th>Statut</th>
                <th>Date dépôt</th>
                <th>Motif / Décision</th>
              </tr>
            </thead>
            <tbody>
              @for (c of credits; track c.id) {
                <tr>
                  <td class="mono"><strong>{{ c.reference }}</strong></td>
                  <td>
                    <span class="badge" [class.badge-telegram]="c.channel === 'TELEGRAM'" [class.badge-angular]="c.channel !== 'TELEGRAM'">
                      {{ c.channel || 'ANGULAR' }}
                    </span>
                  </td>
                  <td>{{ c.type }}</td>
                  <td><strong>{{ c.amount | number:'1.2-2' }} MAD</strong></td>
                  <td>{{ c.duration }} mois</td>
                  <td>
                    <span class="badge"
                          [class.badge-pending]="c.status === 'EN_ATTENTE'"
                          [class.badge-accepted]="c.status === 'ACCEPTEE'"
                          [class.badge-refused]="c.status === 'REFUSEE'">
                      {{ c.status }}
                    </span>
                  </td>
                  <td>{{ c.createdAt | date:'dd/MM/yyyy HH:mm' }}</td>
                  <td>{{ c.decisionReason || 'En cours d\'étude' }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    </div>

    <div class="card">
      <h3>Vérification de la sécurité API côté serveur (Démonstration Soutenance)</h3>
      <p class="text-muted" style="margin-top:0;">
        Testez les restrictions imposées par le backend <code>credit-service</code> pour le rôle <code>CLIENT</code> :
      </p>
      <div style="display:flex; gap:10px; flex-wrap:wrap; margin-bottom:12px;">
        <button class="btn btn-outline btn-sm" (click)="testForbiddenDashboard()">
          Tenter d'accéder au Tableau de bord Conseiller (/credits/stats)
        </button>
        <button class="btn btn-outline btn-sm" (click)="testForbiddenOtherClient()">
          Tenter de lire les demandes d'un autre client
        </button>
      </div>
      @if (rbacResult) {
        <div class="alert" [class.alert-success]="rbacResult.blocked" [class.alert-error]="!rbacResult.blocked">
          <strong>HTTP {{ rbacResult.status }}</strong> — {{ rbacResult.message }}
        </div>
      }
    </div>
  `
})
export class ClientCreditsComponent implements OnInit {
  private readonly api = inject(EbankApiService);
  private readonly auth = inject(AuthService);

  credits: CreditRequest[] = [];
  amount = 25000;
  duration = 24;
  creditType = 'CREDIT_CONSOMMATION';
  confirmStep = false;
  submitting = false;
  errorMsg = '';
  createdCredit: CreditRequest | null = null;
  rbacResult: { blocked: boolean; status: number; message: string } | null = null;

  ngOnInit(): void {
    this.loadCredits();
  }

  loadCredits(): void {
    const customerId = this.auth.currentUser()?.customerId;
    if (!customerId) return;
    this.api.getCustomerCredits(customerId).subscribe({
      next: (list) => (this.credits = list),
      error: (err) => (this.errorMsg = err?.error?.error || 'Impossible de charger vos demandes de crédit.')
    });
  }

  openRecap(): void {
    this.errorMsg = '';
    this.createdCredit = null;
    if (this.amount <= 0 || this.duration <= 0 || this.duration > 360) {
      this.errorMsg = 'Veuillez saisir un montant positif et une durée entre 1 et 360 mois.';
      return;
    }
    this.confirmStep = true;
  }

  confirmDeposit(): void {
    const customerId = this.auth.currentUser()?.customerId;
    if (!customerId) return;
    this.submitting = true;
    this.errorMsg = '';
    this.api.submitCredit({
      customerId,
      amount: this.amount,
      duration: this.duration,
      type: this.creditType
    }).subscribe({
      next: (created) => {
        this.submitting = false;
        this.confirmStep = false;
        this.createdCredit = created;
        this.loadCredits();
      },
      error: (err) => {
        this.submitting = false;
        this.errorMsg = err?.error?.error || 'Erreur lors du dépôt de la demande.';
      }
    });
  }

  testForbiddenDashboard(): void {
    this.api.getCreditStats().subscribe({
      next: () => (this.rbacResult = { blocked: false, status: 200, message: 'ATTENTION : accès autorisé !' }),
      error: (err) => (this.rbacResult = {
        blocked: err.status === 403,
        status: err.status || 0,
        message: err?.error?.error || 'Accès interdit par le serveur.'
      })
    });
  }

  testForbiddenOtherClient(): void {
    const myId = this.auth.currentUser()?.customerId ?? 1;
    const otherId = myId === 1 ? 2 : 1;
    this.api.getCustomerCredits(otherId).subscribe({
      next: () => (this.rbacResult = { blocked: false, status: 200, message: 'ATTENTION : accès autorisé !' }),
      error: (err) => (this.rbacResult = {
        blocked: err.status === 403,
        status: err.status || 0,
        message: err?.error?.error || `Accès aux demandes du client #${otherId} interdit.`
      })
    });
  }
}
