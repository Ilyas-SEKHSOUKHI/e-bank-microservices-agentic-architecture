import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { EbankApiService } from '../../core/ebank-api.service';
import { AuthService } from '../../core/auth.service';
import { MonthlyStatement } from '../../models/ebank.models';

@Component({
  selector: 'app-client-statements',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page-header">
      <div>
        <h1>Mes Relevés Bancaires Mensuels</h1>
        <p>Générés par Spring Batch (<code>RELEVES-SERVICE</code>) — consultez et téléchargez vos propres relevés</p>
      </div>
      <div style="display:flex; gap:8px; align-items:center;">
        <input type="month" [(ngModel)]="monthFilter" (change)="loadStatements()"
               style="padding:8px 10px; border:1px solid #cbd5e1; border-radius:8px;">
        <button class="btn btn-outline btn-sm" (click)="clearFilter()">Tous les mois</button>
      </div>
    </div>

    @if (errorMsg) { <div class="alert alert-error">{{ errorMsg }}</div> }

    <div class="card">
      <h2>Relevés disponibles ({{ statements.length }})</h2>
      @if (statements.length === 0) {
        <div class="empty-state">
          Aucun relevé généré pour cette période. Demandez à un conseiller de lancer le traitement mensuel Spring Batch.
        </div>
      } @else {
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Mois</th>
                <th>Compte</th>
                <th>Solde d'ouverture</th>
                <th>Total Crédits</th>
                <th>Total Débits</th>
                <th>Solde de clôture</th>
                <th>Opérations</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              @for (s of statements; track s.id) {
                <tr>
                  <td><strong>{{ s.statementMonth }}</strong></td>
                  <td class="mono">{{ s.accountId | slice:0:12 }}...</td>
                  <td>{{ s.openingBalance | number:'1.2-2' }} MAD</td>
                  <td class="text-success">+{{ s.totalCredits | number:'1.2-2' }} MAD</td>
                  <td class="text-danger">-{{ s.totalDebits | number:'1.2-2' }} MAD</td>
                  <td><strong>{{ s.closingBalance | number:'1.2-2' }} MAD</strong></td>
                  <td>{{ s.operationCount }}</td>
                  <td style="display:flex; gap:6px; flex-wrap:wrap;">
                    <button class="btn btn-outline btn-sm" (click)="selected = s">Détail</button>
                    <button class="btn btn-primary btn-sm" (click)="download(s, 'pdf')">PDF</button>
                    <button class="btn btn-outline btn-sm" (click)="download(s, 'csv')">CSV</button>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    </div>

    @if (selected) {
      <div class="card">
        <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:12px;">
          <h2 style="margin:0;">Détail du relevé {{ selected.statementMonth }} — Compte {{ selected.accountId }}</h2>
          <button class="btn btn-outline btn-sm" (click)="selected = null">Fermer</button>
        </div>

        <div class="kpi-grid">
          <div class="kpi-card">
            <div class="kpi-label">Solde d'ouverture</div>
            <div class="kpi-value">{{ selected.openingBalance | number:'1.2-2' }} MAD</div>
          </div>
          <div class="kpi-card">
            <div class="kpi-label">Total Crédits</div>
            <div class="kpi-value text-success">+{{ selected.totalCredits | number:'1.2-2' }} MAD</div>
          </div>
          <div class="kpi-card">
            <div class="kpi-label">Total Débits</div>
            <div class="kpi-value text-danger">-{{ selected.totalDebits | number:'1.2-2' }} MAD</div>
          </div>
          <div class="kpi-card">
            <div class="kpi-label">Solde de clôture</div>
            <div class="kpi-value">{{ selected.closingBalance | number:'1.2-2' }} MAD</div>
          </div>
        </div>

        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Date</th>
                <th>Type</th>
                <th>Description</th>
                <th>Montant</th>
              </tr>
            </thead>
            <tbody>
              @for (op of selected.operations; track op.id) {
                <tr>
                  <td>{{ op.operationDate | date:'dd/MM/yyyy HH:mm' }}</td>
                  <td>
                    <span class="badge" [class.badge-credit]="op.type === 'CREDIT'" [class.badge-debit]="op.type === 'DEBIT'">
                      {{ op.type }}
                    </span>
                  </td>
                  <td>{{ op.description }}</td>
                  <td [class.text-success]="op.type === 'CREDIT'" [class.text-danger]="op.type === 'DEBIT'">
                    {{ op.type === 'CREDIT' ? '+' : '-' }}{{ op.amount | number:'1.2-2' }} MAD
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </div>
    }
  `
})
export class ClientStatementsComponent implements OnInit {
  private readonly api = inject(EbankApiService);
  private readonly auth = inject(AuthService);

  statements: MonthlyStatement[] = [];
  selected: MonthlyStatement | null = null;
  monthFilter = '';
  errorMsg = '';

  ngOnInit(): void {
    this.loadStatements();
  }

  loadStatements(): void {
    const customerId = this.auth.currentUser()?.customerId;
    if (!customerId) return;
    this.errorMsg = '';
    this.api.getCustomerStatements(customerId, this.monthFilter || undefined).subscribe({
      next: (list) => (this.statements = list),
      error: (err) => (this.errorMsg = err?.error?.error || 'Impossible de charger vos relevés.')
    });
  }

  clearFilter(): void {
    this.monthFilter = '';
    this.loadStatements();
  }

  download(statement: MonthlyStatement, format: 'pdf' | 'csv'): void {
    this.api.downloadStatement(statement.id, format).subscribe({
      next: (blob) => {
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `releve-${statement.statementMonth}-${statement.accountId.slice(0, 8)}.${format}`;
        a.click();
        window.URL.revokeObjectURL(url);
      },
      error: (err) => (this.errorMsg = err?.error?.error || 'Erreur lors du téléchargement du relevé.')
    });
  }
}
