import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { EbankApiService } from '../../core/ebank-api.service';
import { BankAccount, Customer } from '../../models/ebank.models';

@Component({
  selector: 'app-advisor-customers',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page-header">
      <div>
        <h1>Gestion des Clients &amp; Comptes</h1>
        <p>Connecté à <code>CUSTOMER-SERVICE</code> et <code>EBANK-SERVICE</code> via l'API Gateway</p>
      </div>
      <button class="btn btn-outline" (click)="loadCustomers()">Actualiser</button>
    </div>

    @if (errorMsg) { <div class="alert alert-error">{{ errorMsg }}</div> }
    @if (successMsg) { <div class="alert alert-success">{{ successMsg }}</div> }

    <div class="grid-2">
      <div class="card">
        <h2>Nouveau client</h2>
        <form class="form-grid" (ngSubmit)="addCustomer()">
          <div class="field">
            <label>Nom</label>
            <input type="text" [(ngModel)]="newName" name="newName" placeholder="Ex: Sara" required>
          </div>
          <div class="field">
            <label>Email</label>
            <input type="email" [(ngModel)]="newEmail" name="newEmail" placeholder="sara@gmail.com" required>
          </div>
          <div>
            <button class="btn btn-primary" type="submit">Ajouter client</button>
          </div>
        </form>
      </div>

      <div class="card">
        <h2>Ouvrir un compte bancaire</h2>
        <form class="form-grid" (ngSubmit)="addAccount()">
          <div class="field">
            <label>Client</label>
            <select [(ngModel)]="newAccCustomerId" name="newAccCustomerId">
              @for (c of customers; track c.id) {
                <option [ngValue]="c.id">#{{ c.id }} — {{ c.name }}</option>
              }
            </select>
          </div>
          <div class="field">
            <label>Type</label>
            <select [(ngModel)]="newAccType" name="newAccType">
              <option value="CURRENT-ACCOUNT">CURRENT-ACCOUNT</option>
              <option value="SAVING-ACCOUNT">SAVING-ACCOUNT</option>
            </select>
          </div>
          <div class="field">
            <label>Solde initial (MAD)</label>
            <input type="number" min="0" step="100" [(ngModel)]="newAccBalance" name="newAccBalance" required>
          </div>
          <div>
            <button class="btn btn-success" type="submit">Créer compte</button>
          </div>
        </form>
      </div>
    </div>

    <div class="card">
      <h2>Clients enregistrés ({{ customers.length }})</h2>
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>Nom</th>
              <th>Email</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            @for (c of customers; track c.id) {
              <tr>
                <td><strong>#{{ c.id }}</strong></td>
                <td>{{ c.name }}</td>
                <td>{{ c.email }}</td>
                <td>
                  <button class="btn btn-sm btn-outline" (click)="inspectCustomer(c)">Voir comptes</button>
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    </div>

    @if (selectedCustomer) {
      <div class="card">
        <h2>Comptes de {{ selectedCustomer.name }} (#{{ selectedCustomer.id }}) — {{ selectedAccounts.length }} compte(s)</h2>
        @if (selectedAccounts.length === 0) {
          <div class="empty-state">Aucun compte associé à ce client.</div>
        } @else {
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID du compte</th>
                  <th>Type</th>
                  <th>Solde (MAD)</th>
                </tr>
              </thead>
              <tbody>
                @for (acc of selectedAccounts; track acc.id) {
                  <tr>
                    <td class="mono">{{ acc.id }}</td>
                    <td><span class="badge badge-angular">{{ acc.type }}</span></td>
                    <td><strong>{{ acc.balance | number:'1.2-2' }} MAD</strong></td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        }
      </div>
    }
  `
})
export class AdvisorCustomersComponent implements OnInit {
  private readonly api = inject(EbankApiService);

  customers: Customer[] = [];
  selectedCustomer: Customer | null = null;
  selectedAccounts: BankAccount[] = [];
  newName = '';
  newEmail = '';
  newAccCustomerId = 1;
  newAccType = 'CURRENT-ACCOUNT';
  newAccBalance = 5000;
  errorMsg = '';
  successMsg = '';

  ngOnInit(): void {
    this.loadCustomers();
  }

  loadCustomers(): void {
    this.api.getCustomers().subscribe({
      next: (list) => {
        this.customers = list;
        if (list.length > 0 && !this.selectedCustomer) {
          this.newAccCustomerId = list[0].id;
          this.inspectCustomer(list[0]);
        }
      },
      error: () => (this.errorMsg = 'Impossible de charger la liste des clients.')
    });
  }

  inspectCustomer(customer: Customer): void {
    this.selectedCustomer = customer;
    this.api.getCustomerAccounts(customer.id).subscribe({
      next: (accs) => (this.selectedAccounts = accs),
      error: () => (this.selectedAccounts = [])
    });
  }

  addCustomer(): void {
    if (!this.newName.trim() || !this.newEmail.trim()) return;
    this.errorMsg = '';
    this.api.createCustomer({ name: this.newName.trim(), email: this.newEmail.trim() }).subscribe({
      next: (created) => {
        this.successMsg = `Client ${created.name} (#${created.id}) créé avec succès.`;
        this.newName = '';
        this.newEmail = '';
        this.loadCustomers();
      },
      error: () => (this.errorMsg = 'Erreur lors de la création du client.')
    });
  }

  addAccount(): void {
    this.errorMsg = '';
    this.api.createAccount({
      customerId: this.newAccCustomerId,
      type: this.newAccType,
      balance: this.newAccBalance
    }).subscribe({
      next: (acc) => {
        this.successMsg = `Compte ${acc.id.slice(0, 8)}... créé pour le client #${acc.customerId}.`;
        if (this.selectedCustomer?.id === acc.customerId) {
          this.inspectCustomer(this.selectedCustomer);
        }
      },
      error: () => (this.errorMsg = 'Erreur lors de la création du compte.')
    });
  }
}
