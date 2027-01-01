import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { EbankApiService } from '../../core/ebank-api.service';
import { AccountOperation } from '../../models/ebank.models';

interface AccountAggregate {
  accountId: string;
  count: number;
  totalCredits: number;
  totalDebits: number;
}

@Component({
  selector: 'app-advisor-analytics',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page-header">
      <div>
        <h1>Analytics Opérations en Temps Réel</h1>
        <p>Actualisation automatique toutes les 5 secondes (prêt pour Kafka Streams / <code>DATA-ANALYTICS-SERVICE</code>)</p>
      </div>
      <div style="display:flex; gap:10px; align-items:center;">
        <span class="live-badge" [class.live-paused]="!autoRefresh">
          {{ autoRefresh ? '● Temps réel (5s)' : '⏸ En pause' }}
        </span>
        <input type="month" [(ngModel)]="selectedMonth" (change)="refresh()"
               style="padding:7px 10px; border:1px solid #cbd5e1; border-radius:8px;">
        <button class="btn btn-outline btn-sm" (click)="toggleAutoRefresh()">
          {{ autoRefresh ? 'Pause' : 'Reprendre' }}
        </button>
      </div>
    </div>

    <div class="alert alert-info">
      <strong>Source active :</strong> {{ sourceLabel }} · Dernière mise à jour : {{ lastUpdated | date:'HH:mm:ss' }}
    </div>

    <div class="kpi-grid">
      <div class="kpi-card">
        <div class="kpi-label">Nombre d'opérations</div>
        <div class="kpi-value">{{ totalOps }}</div>
        <div class="kpi-sub">Période {{ selectedMonth }}</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Cumul Crédits</div>
        <div class="kpi-value text-success">+{{ totalCredits | number:'1.2-2' }} MAD</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Cumul Débits</div>
        <div class="kpi-value text-danger">-{{ totalDebits | number:'1.2-2' }} MAD</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Flux net</div>
        <div class="kpi-value">{{ (totalCredits - totalDebits) | number:'1.2-2' }} MAD</div>
      </div>
    </div>

    <div class="card">
      <h2>Indicateurs cumulés par compte ({{ aggregates.length }} compte(s) actif(s))</h2>
      @if (aggregates.length === 0) {
        <div class="empty-state">Aucune opération sur cette période.</div>
      } @else {
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Compte</th>
                <th>Opérations</th>
                <th>Total Crédits</th>
                <th>Total Débits</th>
                <th>Volume relatif</th>
              </tr>
            </thead>
            <tbody>
              @for (a of aggregates; track a.accountId) {
                <tr>
                  <td class="mono">{{ a.accountId }}</td>
                  <td><strong>{{ a.count }}</strong></td>
                  <td class="text-success">+{{ a.totalCredits | number:'1.2-2' }} MAD</td>
                  <td class="text-danger">-{{ a.totalDebits | number:'1.2-2' }} MAD</td>
                  <td style="min-width:160px;">
                    <div class="bar-track">
                      <div class="bar-fill" style="background:var(--primary);"
                           [style.width.%]="maxVolume > 0 ? ((a.totalCredits + a.totalDebits) / maxVolume) * 100 : 0"></div>
                    </div>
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
    .live-badge {
      padding: 6px 12px; border-radius: 999px; font-size: 0.8rem; font-weight: 700;
      background: #dcfce7; color: #166534;
    }
    .live-badge.live-paused { background: #e2e8f0; color: #475569; }
  `]
})
export class AdvisorAnalyticsComponent implements OnInit, OnDestroy {
  private readonly api = inject(EbankApiService);
  private timer: ReturnType<typeof setInterval> | null = null;

  selectedMonth = this.currentMonth();
  autoRefresh = true;
  lastUpdated = new Date();
  sourceLabel = 'Flux temps réel (EBANK-SERVICE — prêt pour bascule automatique Kafka Streams)';
  totalOps = 0;
  totalCredits = 0;
  totalDebits = 0;
  aggregates: AccountAggregate[] = [];
  maxVolume = 0;

  ngOnInit(): void {
    this.refresh();
    this.timer = setInterval(() => {
      if (this.autoRefresh) this.refresh();
    }, 5000);
  }

  ngOnDestroy(): void {
    if (this.timer) clearInterval(this.timer);
  }

  toggleAutoRefresh(): void {
    this.autoRefresh = !this.autoRefresh;
  }

  refresh(): void {
    this.api.getOperationsByMonth(this.selectedMonth).subscribe({
      next: (ops: AccountOperation[]) => {
        this.lastUpdated = new Date();
        this.totalOps = ops.length;
        let cred = 0;
        let deb = 0;
        const byAccount = new Map<string, AccountAggregate>();

        for (const op of ops) {
          const entry = byAccount.get(op.accountId) ?? {
            accountId: op.accountId,
            count: 0,
            totalCredits: 0,
            totalDebits: 0
          };
          entry.count++;
          if (op.type === 'CREDIT') {
            cred += op.amount;
            entry.totalCredits += op.amount;
          } else {
            deb += op.amount;
            entry.totalDebits += op.amount;
          }
          byAccount.set(op.accountId, entry);
        }

        this.totalCredits = cred;
        this.totalDebits = deb;
        this.aggregates = Array.from(byAccount.values());
        this.maxVolume = this.aggregates.reduce((m, a) => Math.max(m, a.totalCredits + a.totalDebits), 0);
      },
      error: () => {
        this.sourceLabel = 'En attente de connexion à la Gateway (9999)...';
      }
    });
  }

  private currentMonth(): string {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
  }
}
