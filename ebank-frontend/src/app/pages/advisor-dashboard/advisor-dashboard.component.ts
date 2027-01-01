import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { EbankApiService } from '../../core/ebank-api.service';
import { CreditStats } from '../../models/ebank.models';

@Component({
  selector: 'app-advisor-dashboard',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page-header">
      <div>
        <h1>Tableau de bord Conseiller</h1>
        <p>Indicateurs consolidés des demandes de crédit (canaux Angular + Telegram)</p>
      </div>
      <button class="btn btn-outline" (click)="loadStats()">Actualiser</button>
    </div>

    @if (errorMsg) { <div class="alert alert-error">{{ errorMsg }}</div> }

    <div class="card">
      <h3>Filtre sur la période de dépôt</h3>
      <div class="form-grid">
        <div class="field">
          <label>Date début</label>
          <input type="date" [(ngModel)]="fromDate">
        </div>
        <div class="field">
          <label>Date fin</label>
          <input type="date" [(ngModel)]="toDate">
        </div>
        <div style="display:flex; gap:8px;">
          <button class="btn btn-primary" (click)="loadStats()">Appliquer le filtre</button>
          <button class="btn btn-outline" (click)="resetFilter()">Réinitialiser</button>
        </div>
      </div>
    </div>

    @if (stats) {
      <div class="kpi-grid">
        <div class="kpi-card">
          <div class="kpi-label">Total demandes</div>
          <div class="kpi-value">{{ stats.totalCount }}</div>
          <div class="kpi-sub">Angular : {{ stats.angularCount }} · Telegram : {{ stats.telegramCount }}</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">En attente</div>
          <div class="kpi-value" style="color:var(--warning);">{{ stats.pendingCount }}</div>
          <div class="kpi-sub">À traiter par un conseiller</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">Acceptées</div>
          <div class="kpi-value" style="color:var(--success);">{{ stats.acceptedCount }}</div>
          <div class="kpi-sub">{{ percent(stats.acceptedCount, stats.totalCount) }}% du total</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">Refusées</div>
          <div class="kpi-value" style="color:var(--danger);">{{ stats.refusedCount }}</div>
          <div class="kpi-sub">{{ percent(stats.refusedCount, stats.totalCount) }}% du total</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">Délai moyen de décision</div>
          <div class="kpi-value">{{ stats.averageDecisionDelayHours | number:'1.1-2' }} h</div>
          <div class="kpi-sub">({{ stats.averageDecisionDelayMinutes | number:'1.0-1' }} minutes en moyenne)</div>
        </div>
      </div>

      <div class="grid-2">
        <div class="card">
          <h2>Répartition par statut</h2>
          <div class="metric-row">
            <div class="metric-head"><span>En attente</span><strong>{{ stats.pendingCount }}</strong></div>
            <div class="bar-track"><div class="bar-fill" style="background:var(--warning);" [style.width.%]="percent(stats.pendingCount, stats.totalCount)"></div></div>
          </div>
          <div class="metric-row">
            <div class="metric-head"><span>Acceptées</span><strong>{{ stats.acceptedCount }}</strong></div>
            <div class="bar-track"><div class="bar-fill" style="background:var(--success);" [style.width.%]="percent(stats.acceptedCount, stats.totalCount)"></div></div>
          </div>
          <div class="metric-row">
            <div class="metric-head"><span>Refusées</span><strong>{{ stats.refusedCount }}</strong></div>
            <div class="bar-track"><div class="bar-fill" style="background:var(--danger);" [style.width.%]="percent(stats.refusedCount, stats.totalCount)"></div></div>
          </div>
        </div>

        <div class="card">
          <h2>Répartition par canal de dépôt</h2>
          <p class="text-muted" style="margin-top:0;">Les deux canaux (Angular et Telegram via MCP) alimentent les mêmes indicateurs.</p>
          <div class="metric-row">
            <div class="metric-head"><span>Portail Web Angular</span><strong>{{ stats.angularCount }}</strong></div>
            <div class="bar-track"><div class="bar-fill" style="background:var(--primary);" [style.width.%]="percent(stats.angularCount, stats.totalCount)"></div></div>
          </div>
          <div class="metric-row">
            <div class="metric-head"><span>Chatbot Telegram (MCP)</span><strong>{{ stats.telegramCount }}</strong></div>
            <div class="bar-track"><div class="bar-fill" style="background:#7c3aed;" [style.width.%]="percent(stats.telegramCount, stats.totalCount)"></div></div>
          </div>
        </div>
      </div>
    }
  `,
  styles: [`
    .metric-row { margin-bottom: 14px; }
    .metric-head { display: flex; justify-content: space-between; font-size: 0.88rem; margin-bottom: 5px; }
  `]
})
export class AdvisorDashboardComponent implements OnInit {
  private readonly api = inject(EbankApiService);

  stats: CreditStats | null = null;
  fromDate = '';
  toDate = '';
  errorMsg = '';

  ngOnInit(): void {
    this.loadStats();
  }

  loadStats(): void {
    this.errorMsg = '';
    this.api.getCreditStats(this.fromDate || undefined, this.toDate || undefined).subscribe({
      next: (s) => (this.stats = s),
      error: (err) => (this.errorMsg = err?.error?.error || 'Impossible de charger les statistiques conseiller.')
    });
  }

  resetFilter(): void {
    this.fromDate = '';
    this.toDate = '';
    this.loadStats();
  }

  percent(part: number, total: number): number {
    return total > 0 ? Math.round((part / total) * 100) : 0;
  }
}
