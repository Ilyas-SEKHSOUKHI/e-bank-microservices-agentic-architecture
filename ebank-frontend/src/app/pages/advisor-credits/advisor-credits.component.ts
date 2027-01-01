import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { EbankApiService } from '../../core/ebank-api.service';
import { CreditRequest } from '../../models/ebank.models';

@Component({
  selector: 'app-advisor-credits',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page-header">
      <div>
        <h1>Traitement des Demandes de Crédit</h1>
        <p>Acceptez ou refusez les demandes en attente (Angular et Telegram) en renseignant un motif</p>
      </div>
      <div style="display:flex; gap:8px; align-items:center;">
        <select [(ngModel)]="statusFilter" (change)="loadCredits()"
                style="padding:8px 12px; border:1px solid #cbd5e1; border-radius:8px;">
          <option value="">Tous les statuts</option>
          <option value="EN_ATTENTE">En attente</option>
          <option value="ACCEPTEE">Acceptées</option>
          <option value="REFUSEE">Refusées</option>
        </select>
        <button class="btn btn-outline" (click)="loadCredits()">Actualiser</button>
      </div>
    </div>

    @if (errorMsg) { <div class="alert alert-error">{{ errorMsg }}</div> }
    @if (successMsg) { <div class="alert alert-success">{{ successMsg }}</div> }

    <div class="card">
      <h2>Liste des demandes ({{ credits.length }})</h2>
      @if (credits.length === 0) {
        <div class="empty-state">Aucune demande trouvée pour ce filtre.</div>
      } @else {
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Référence</th>
                <th>Client</th>
                <th>Canal</th>
                <th>Montant</th>
                <th>Durée</th>
                <th>Type</th>
                <th>Statut</th>
                <th>Décision / Action Conseiller</th>
              </tr>
            </thead>
            <tbody>
              @for (c of credits; track c.id) {
                <tr>
                  <td class="mono"><strong>{{ c.reference }}</strong></td>
                  <td>Client #{{ c.customerId }}</td>
                  <td>
                    <span class="badge" [class.badge-telegram]="c.channel === 'TELEGRAM'" [class.badge-angular]="c.channel !== 'TELEGRAM'">
                      {{ c.channel || 'ANGULAR' }}
                    </span>
                  </td>
                  <td><strong>{{ c.amount | number:'1.2-2' }} MAD</strong></td>
                  <td>{{ c.duration }} mois</td>
                  <td>{{ c.type }}</td>
                  <td>
                    <span class="badge"
                          [class.badge-pending]="c.status === 'EN_ATTENTE'"
                          [class.badge-accepted]="c.status === 'ACCEPTEE'"
                          [class.badge-refused]="c.status === 'REFUSEE'">
                      {{ c.status }}
                    </span>
                  </td>
                  <td>
                    @if (c.status === 'EN_ATTENTE') {
                      <div class="decision-box">
                        <input type="text"
                               [(ngModel)]="reasons[c.id]"
                               placeholder="Motif de la décision (obligatoire si refus)"
                               class="reason-input">
                        <button class="btn btn-success btn-sm" (click)="decide(c, 'ACCEPTEE')" [disabled]="busyId === c.id">
                          Accepter
                        </button>
                        <button class="btn btn-danger btn-sm" (click)="decide(c, 'REFUSEE')" [disabled]="busyId === c.id">
                          Refuser
                        </button>
                      </div>
                    } @else {
                      <div class="decided-info">
                        <strong>Décision définitive :</strong> {{ c.decisionReason }}
                        @if (c.decidedAt) {
                          <div class="text-muted" style="font-size:0.78rem;">Traitée le {{ c.decidedAt | date:'dd/MM/yyyy HH:mm' }}</div>
                        }
                      </div>
                    }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    </div>
  `,
  styles: [`
    .decision-box { display: flex; gap: 6px; align-items: center; flex-wrap: wrap; }
    .reason-input {
      padding: 6px 10px; border: 1px solid #cbd5e1; border-radius: 6px;
      font-size: 0.82rem; min-width: 210px;
    }
    .decided-info { font-size: 0.84rem; color: #334155; }
  `]
})
export class AdvisorCreditsComponent implements OnInit {
  private readonly api = inject(EbankApiService);

  credits: CreditRequest[] = [];
  reasons: Record<number, string> = {};
  statusFilter = '';
  busyId: number | null = null;
  errorMsg = '';
  successMsg = '';

  ngOnInit(): void {
    this.loadCredits();
  }

  loadCredits(): void {
    this.errorMsg = '';
    this.api.getAllCredits(undefined, undefined, this.statusFilter || undefined).subscribe({
      next: (list) => (this.credits = list),
      error: (err) => (this.errorMsg = err?.error?.error || 'Impossible de charger les demandes de crédit.')
    });
  }

  decide(credit: CreditRequest, status: 'ACCEPTEE' | 'REFUSEE'): void {
    const reason = (this.reasons[credit.id] || '').trim();
    if (status === 'REFUSEE' && !reason) {
      this.errorMsg = `Un motif est obligatoire pour refuser la demande ${credit.reference}.`;
      return;
    }
    this.busyId = credit.id;
    this.errorMsg = '';
    this.successMsg = '';
    this.api.decideCredit(credit.id, status, reason || 'Dossier approuvé par le conseiller.').subscribe({
      next: (updated) => {
        this.busyId = null;
        this.successMsg = `Demande ${updated.reference} marquée ${updated.status} (décision définitive enregistrée).`;
        this.loadCredits();
      },
      error: (err) => {
        this.busyId = null;
        this.errorMsg = err?.error?.error || 'Erreur lors du traitement de la demande.';
      }
    });
  }
}
