import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { EbankApiService } from '../../core/ebank-api.service';
import { AuthService } from '../../core/auth.service';
import { TelegramLinkGenerated, TelegramLinkStatus } from '../../models/ebank.models';

@Component({
  selector: 'app-client-telegram',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="page-header">
      <div>
        <h1>Associer mon compte Telegram</h1>
        <p>Liez votre identité E-Bank authentifiée à votre bot Telegram pour déposer et suivre vos crédits via MCP</p>
      </div>
      <button class="btn btn-outline" (click)="loadStatus()">Vérifier le statut</button>
    </div>

    @if (errorMsg) { <div class="alert alert-error">{{ errorMsg }}</div> }
    @if (copiedMsg) { <div class="alert alert-success">{{ copiedMsg }}</div> }

    <div class="grid-2">
      <div class="card">
        <h2>État de la liaison</h2>
        @if (status?.linked) {
          <div class="alert alert-success">
            <strong>Compte Telegram associé !</strong><br>
            Chat ID : <span class="mono">{{ status?.telegramChatId }}</span>
            @if (status?.telegramUsername) { · &#64;{{ status?.telegramUsername }} }
          </div>
          <p class="text-muted">
            Toutes vos demandes de crédit confirmées depuis Telegram sont rattachées automatiquement à votre compte client
            (ID #{{ status?.customerId }}) et visibles dans votre espace Angular.
          </p>
          <button class="btn btn-danger btn-sm" (click)="unlink()">Dissocier mon compte Telegram</button>
        } @else {
          <div class="alert alert-warning">
            Votre compte Telegram n'est pas encore associé.
          </div>
          <button class="btn btn-primary" (click)="generateCode()" [disabled]="generating">
            {{ generating ? 'Génération...' : 'Générer un code de liaison (15 min)' }}
          </button>

          @if (generated) {
            <div class="code-box">
              <div class="kpi-label">Commande à envoyer à votre bot Telegram :</div>
              <div class="code-value mono">/link {{ generated.linkCode }}</div>
              <div class="kpi-sub">Valable jusqu'à {{ generated.expiresAt | date:'HH:mm:ss' }}</div>
              <button class="btn btn-outline btn-sm" style="margin-top:10px;" (click)="copyCommand()">
                Copier la commande
              </button>
            </div>
          }
        }
      </div>

      <div class="card">
        <h2>Parcours sécurisé sur Telegram (MCP)</h2>
        <ol class="steps-list">
          <li><strong>Liaison :</strong> générez le code ci-contre et envoyez <code class="mono">/link EBK-XXXXXX</code> au bot Telegram.</li>
          <li><strong>Dépôt crédit :</strong> indiquez le montant et la durée (ex : <em>« Je veux un crédit de 25000 MAD sur 24 mois »</em>).</li>
          <li><strong>Confirmation explicite :</strong> le bot affiche un récapitulatif et attend <code>CONFIRMER</code> ou <code>OUI</code>. Si vous annulez ou interrompez l'échange, <strong>aucune demande n'est créée</strong>.</li>
          <li><strong>Extension Suivi :</strong> envoyez <code class="mono">/mescredits</code> pour consulter le statut de vos propres demandes directement depuis Telegram.</li>
        </ol>
      </div>
    </div>
  `,
  styles: [`
    .code-box {
      margin-top: 16px; padding: 16px; border-radius: 10px;
      background: #f8fafc; border: 2px dashed #2563eb; text-align: center;
    }
    .code-value { font-size: 1.4rem; font-weight: 800; color: #1d4ed8; margin: 8px 0; }
    .steps-list { padding-left: 20px; margin: 0; }
    .steps-list li { margin-bottom: 10px; color: #334155; font-size: 0.92rem; }
  `]
})
export class ClientTelegramComponent implements OnInit {
  private readonly api = inject(EbankApiService);
  private readonly auth = inject(AuthService);

  status: TelegramLinkStatus | null = null;
  generated: TelegramLinkGenerated | null = null;
  generating = false;
  errorMsg = '';
  copiedMsg = '';

  ngOnInit(): void {
    this.loadStatus();
  }

  loadStatus(): void {
    const customerId = this.auth.currentUser()?.customerId;
    if (!customerId) return;
    this.errorMsg = '';
    this.api.getTelegramLinkStatus(customerId).subscribe({
      next: (s) => (this.status = s),
      error: (err) => (this.errorMsg = err?.error?.error || 'Impossible de vérifier la liaison Telegram.')
    });
  }

  generateCode(): void {
    const user = this.auth.currentUser();
    if (!user?.customerId) return;
    this.generating = true;
    this.errorMsg = '';
    this.api.generateTelegramLink(user.customerId, user.name).subscribe({
      next: (res) => {
        this.generating = false;
        this.generated = res;
      },
      error: (err) => {
        this.generating = false;
        this.errorMsg = err?.error?.error || 'Erreur lors de la génération du code.';
      }
    });
  }

  copyCommand(): void {
    if (!this.generated) return;
    const cmd = `/link ${this.generated.linkCode}`;
    navigator.clipboard?.writeText(cmd);
    this.copiedMsg = `Commande "${cmd}" copiée dans le presse-papiers !`;
    setTimeout(() => (this.copiedMsg = ''), 3500);
  }

  unlink(): void {
    const customerId = this.auth.currentUser()?.customerId;
    if (!customerId) return;
    this.api.unlinkTelegram(customerId).subscribe({
      next: () => {
        this.generated = null;
        this.loadStatus();
      },
      error: (err) => (this.errorMsg = err?.error?.error || 'Erreur lors de la dissociation.')
    });
  }
}
