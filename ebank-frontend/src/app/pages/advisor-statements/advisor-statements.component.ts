import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { EbankApiService } from '../../core/ebank-api.service';
import { BatchGenerationResponse, MonthlyStatement } from '../../models/ebank.models';

@Component({
  selector: 'app-advisor-statements',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page-header">
      <div>
        <h1>Relevés Mensuels — Console Spring Batch</h1>
        <p>Lancez la génération mensuelle (<code>ItemReader → ItemProcessor → ItemWriter</code>) et vérifiez l'unicité 0 doublon</p>
      </div>
      <button class="btn btn-outline" (click)="loadStatements()">Actualiser la liste</button>
    </div>

    @if (errorMsg) { <div class="alert alert-error">{{ errorMsg }}</div> }

    <div class="card">
      <h2>Exécuter le Job Spring Batch</h2>
      <div class="form-grid">
        <div class="field">
          <label>Mois à traiter (YYYY-MM)</label>
          <input type="month" [(ngModel)]="targetMonth">
        </div>
        <div>
          <button class="btn btn-primary" (click)="triggerBatch()" [disabled]="running">
            {{ running ? 'Exécution en cours...' : 'Lancer le Job Spring Batch' }}
          </button>
        </div>
      </div>

      @if (runHistory.length > 0) {
        <div class="table-wrap" style="margin-top:16px;">
          <table>
            <thead>
              <tr>
                <th>Exécution #</th>
                <th>Mois</th>
                <th>Statut Job</th>
                <th>Comptes lus</th>
                <th>Relevés créés</th>
                <th>Doublons ignorés</th>
                <th>Total en base (ce mois)</th>
              </tr>
            </thead>
            <tbody>
              @for (r of runHistory; track $index) {
                <tr>
                  <td class="mono">#{{ r.jobExecutionId }}</td>
                  <td><strong>{{ r.month }}</strong></td>
                  <td><span class="badge badge-accepted">{{ r.jobStatus }}</span></td>
                  <td>{{ r.readCount }}</td>
                  <td class="text-success">{{ r.createdCount }}</td>
                  <td><span class="badge badge-pending">{{ r.skippedDuplicatesCount }}</span></td>
                  <td><strong>{{ r.totalStatementsForMonth }}</strong></td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    </div>

    <div class="card">
      <h2>Relevés générés ({{ statements.length }})</h2>
      @if (statements.length === 0) {
        <div class="empty-state">Aucun relevé en base. Cliquez sur « Lancer le Job Spring Batch » ci-dessus.</div>
      } @else {
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Mois</th>
                <th>Client</th>
                <th>Compte</th>
                <th>Ouverture</th>
                <th>Crédits</th>
                <th>Débits</th>
                <th>Clôture</th>
                <th>Opérations</th>
                <th>Export</th>
              </tr>
            </thead>
            <tbody>
              @for (s of statements; track s.id) {
                <tr>
                  <td><strong>{{ s.statementMonth }}</strong></td>
                  <td>Client #{{ s.customerId }}</td>
                  <td class="mono">{{ s.accountId | slice:0:12 }}...</td>
                  <td>{{ s.openingBalance | number:'1.2-2' }}</td>
                  <td class="text-success">+{{ s.totalCredits | number:'1.2-2' }}</td>
                  <td class="text-danger">-{{ s.totalDebits | number:'1.2-2' }}</td>
                  <td><strong>{{ s.closingBalance | number:'1.2-2' }} MAD</strong></td>
                  <td>{{ s.operationCount }}</td>
                  <td style="display:flex; gap:6px;">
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
  `
})
export class AdvisorStatementsComponent implements OnInit {
  private readonly api = inject(EbankApiService);

  targetMonth = this.computePreviousMonth();
  running = false;
  runHistory: BatchGenerationResponse[] = [];
  statements: MonthlyStatement[] = [];
  errorMsg = '';

  ngOnInit(): void {
    this.loadStatements();
  }

  triggerBatch(): void {
    if (!this.targetMonth) return;
    this.running = true;
    this.errorMsg = '';
    this.api.generateMonthlyStatements(this.targetMonth).subscribe({
      next: (res) => {
        this.running = false;
        this.runHistory = [res, ...this.runHistory];
        this.loadStatements();
      },
      error: (err) => {
        this.running = false;
        this.errorMsg = err?.error?.error || 'Erreur lors du lancement du job Spring Batch.';
      }
    });
  }

  loadStatements(): void {
    this.api.getAllStatements().subscribe({
      next: (list) => (this.statements = list),
      error: (err) => (this.errorMsg = err?.error?.error || 'Impossible de charger les relevés.')
    });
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
      error: () => (this.errorMsg = 'Erreur lors du téléchargement.')
    });
  }

  private computePreviousMonth(): string {
    const d = new Date();
    d.setDate(1); // sinon le 31 mars moins un mois donnerait encore mars
    d.setMonth(d.getMonth() - 1);
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    return `${y}-${m}`;
  }
}
