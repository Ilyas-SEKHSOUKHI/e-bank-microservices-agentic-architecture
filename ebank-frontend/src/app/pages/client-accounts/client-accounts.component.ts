import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { EbankApiService } from '../../core/ebank-api.service';
import { AuthService } from '../../core/auth.service';
import { AccountOperation, BankAccount } from '../../models/ebank.models';

@Component({
  selector: 'app-client-accounts',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page-header">
      <div>
        <h1>Mes Comptes &amp; Opérations</h1>
        <p>Consultation en temps réel via API Gateway (<code>EBANK-SERVICE</code>)</p>
      </div>
      <button class="btn btn-outline" (click)="loadAccounts()">Actualiser</button>
    </div>

    @if (errorMsg) { <div class="alert alert-error">{{ errorMsg }}</div> }
    @if (successMsg) { <div class="alert alert-success">{{ successMsg }}</div> }

    <div class="kpi-grid">
      <div class="kpi-card">
        <div class="kpi-label">Nombre de comptes</div>
        <div class="kpi-value">{{ accounts.length }}</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Solde cumulé</div>
        <div class="kpi-value">{{ totalBalance | number:'1.2-2' }} MAD</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Opérations sur compte actif</div>
        <div class="kpi-value">{{ operations.length }}</div>
      </div>
    </div>

    <div class="card">
      <h2>Mes comptes bancaires</h2>
      @if (loading) {
        <p class="text-muted">Chargement des comptes...</p>
      } @else if (accounts.length === 0) {
        <div class="empty-state">Aucun compte trouvé pour ce client.</div>
      } @else {
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Identifiant du compte</th>
                <th>Type</th>
                <th>Solde (MAD)</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              @for (acc of accounts; track acc.id) {
                <tr [class.selected-row]="selectedAccount?.id === acc.id">
                  <td class="mono">{{ acc.id }}</td>
                  <td><span class="badge badge-angular">{{ acc.type }}</span></td>
                  <td><strong>{{ acc.balance | number:'1.2-2' }} MAD</strong></td>
                  <td>
                    <button class="btn btn-sm btn-primary" (click)="selectAccount(acc)">
                      Voir opérations
                    </button>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    </div>

    @if (selectedAccount) {
      <div class="grid-2">
        <div class="card">
          <h3>Nouvelle opération sur {{ selectedAccount.id | slice:0:8 }}...</h3>
          <form class="form-grid" (ngSubmit)="submitOperation()">
            <div class="field">
              <label>Type</label>
              <select [(ngModel)]="opType" name="opType">
                <option value="CREDIT">CRÉDIT (Versement)</option>
                <option value="DEBIT">DÉBIT (Retrait / Paiement)</option>
              </select>
            </div>
            <div class="field">
              <label>Montant (MAD)</label>
              <input type="number" min="1" step="0.01" [(ngModel)]="opAmount" name="opAmount" required>
            </div>
            <div class="field">
              <label>Libellé</label>
              <input type="text" [(ngModel)]="opDescription" name="opDescription" placeholder="Ex: Virement, Achat..." required>
            </div>
            <div>
              <button class="btn btn-success" type="submit" [disabled]="submittingOp">
                {{ submittingOp ? 'Enregistrement...' : 'Exécuter' }}
              </button>
            </div>
          </form>
        </div>

        <div class="card">
          <h3>Historique des opérations ({{ operations.length }})</h3>
          @if (operations.length === 0) {
            <div class="empty-state">Aucune opération enregistrée sur ce compte.</div>
          } @else {
            <div class="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Date</th>
                    <th>Type</th>
                    <th>Libellé</th>
                    <th>Montant</th>
                  </tr>
                </thead>
                <tbody>
                  @for (op of operations; track op.id) {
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
          }
        </div>
      </div>
    }
  `,
  styles: [`
    .selected-row td { background: #eff6ff !important; }
  `]
})
export class ClientAccountsComponent implements OnInit {
  private readonly api = inject(EbankApiService);
  private readonly auth = inject(AuthService);

  accounts: BankAccount[] = [];
  selectedAccount: BankAccount | null = null;
  operations: AccountOperation[] = [];
  loading = false;
  submittingOp = false;
  errorMsg = '';
  successMsg = '';

  opType: 'CREDIT' | 'DEBIT' = 'CREDIT';
  opAmount = 500;
  opDescription = 'Versement Angular';

  get totalBalance(): number {
    return this.accounts.reduce((acc, a) => acc + a.balance, 0);
  }

  ngOnInit(): void {
    this.loadAccounts();
  }

  loadAccounts(): void {
    const customerId = this.auth.currentUser()?.customerId;
    if (!customerId) return;
    this.loading = true;
    this.errorMsg = '';
    this.api.getCustomerAccounts(customerId).subscribe({
      next: (list) => {
        this.accounts = list;
        this.loading = false;
        if (list.length > 0) {
          const keep = this.selectedAccount ? list.find(a => a.id === this.selectedAccount?.id) : list[0];
          this.selectAccount(keep ?? list[0]);
        }
      },
      error: (err) => {
        this.loading = false;
        this.errorMsg = err?.error?.error || 'Impossible de charger les comptes (vérifiez la Gateway 9999 et ebank-service).';
      }
    });
  }

  selectAccount(account: BankAccount): void {
    this.selectedAccount = account;
    this.api.getAccountOperations(account.id).subscribe({
      next: (ops) => (this.operations = ops),
      error: () => (this.operations = [])
    });
  }

  submitOperation(): void {
    if (!this.selectedAccount || this.opAmount <= 0) return;
    this.submittingOp = true;
    this.errorMsg = '';
    this.successMsg = '';
    this.api.recordOperation(this.selectedAccount.id, {
      type: this.opType,
      amount: this.opAmount,
      description: this.opDescription
    }).subscribe({
      next: () => {
        this.submittingOp = false;
        this.successMsg = `Opération ${this.opType} de ${this.opAmount} MAD enregistrée avec succès.`;
        this.loadAccounts();
      },
      error: (err) => {
        this.submittingOp = false;
        this.errorMsg = err?.error?.error || 'Erreur lors de l\'enregistrement de l\'opération.';
      }
    });
  }
}
