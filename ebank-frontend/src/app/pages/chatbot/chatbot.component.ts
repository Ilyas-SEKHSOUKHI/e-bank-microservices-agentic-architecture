import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { EbankApiService } from '../../core/ebank-api.service';
import { AuthService } from '../../core/auth.service';

interface ChatMessage {
  sender: 'user' | 'bot';
  text: string;
  time: Date;
}

@Component({
  selector: 'app-chatbot',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page-header">
      <div>
        <h1>Assistant IA E-Bank (Gemini + MCP)</h1>
        <p>Connecté via Gateway à <code>EBANK-BOT</code> (outils MCP : {{ auth.hasRole('CONSEILLER') ? 'clients, comptes, opérations' : 'vos comptes et vos opérations' }})</p>
      </div>
    </div>

    <div class="card chat-shell">
      <div class="suggestions">
        @if (auth.hasRole('CONSEILLER')) {
          <button class="chip" (click)="sendQuick('Donne-moi la liste des clients')">Liste des clients</button>
          <button class="chip" (click)="sendQuick('Donne-moi les comptes bancaires du client 1 sous forme de tableau')">Comptes du client 1</button>
        } @else {
          <button class="chip" (click)="sendQuick('Quels sont mes comptes ?')">Mes comptes</button>
        }
        <button class="chip" (click)="sendQuick('Quelle est la recette du couscous ?')">Test hors-sujet</button>
      </div>

      <div class="messages">
        @for (m of messages; track $index) {
          <div class="msg" [class.msg-user]="m.sender === 'user'" [class.msg-bot]="m.sender === 'bot'">
            <div class="msg-bubble">{{ m.text }}</div>
            <div class="msg-time">{{ m.time | date:'HH:mm:ss' }}</div>
          </div>
        }
        @if (loading) {
          <div class="msg msg-bot">
            <div class="msg-bubble text-muted">L'assistant réfléchit et interroge les serveurs MCP...</div>
          </div>
        }
      </div>

      <form class="chat-form" (ngSubmit)="send()">
        <input type="text" [(ngModel)]="query" name="query"
               placeholder="Posez une question bancaire (clients, comptes, opérations)..."
               [disabled]="loading" required>
        <button class="btn btn-primary" type="submit" [disabled]="loading || !query.trim()">Envoyer</button>
      </form>
    </div>
  `,
  styles: [`
    .chat-shell { display: flex; flex-direction: column; height: 70vh; min-height: 460px; }
    .suggestions { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 14px; }
    .chip {
      background: #eff6ff; color: #1d4ed8; border: 1px solid #bfdbfe; border-radius: 999px;
      padding: 6px 12px; font-size: 0.82rem; font-weight: 600; cursor: pointer;
    }
    .chip:hover { background: #dbeafe; }
    .messages {
      flex: 1; overflow-y: auto; padding: 12px; background: #f8fafc;
      border: 1px solid var(--border); border-radius: 10px; margin-bottom: 14px;
      display: flex; flex-direction: column; gap: 12px;
    }
    .msg { max-width: 82%; display: flex; flex-direction: column; }
    .msg-user { align-self: flex-end; align-items: flex-end; }
    .msg-bot { align-self: flex-start; align-items: flex-start; }
    .msg-bubble {
      padding: 10px 14px; border-radius: 12px; white-space: pre-wrap; font-size: 0.9rem;
    }
    .msg-user .msg-bubble { background: var(--primary); color: #fff; border-bottom-right-radius: 4px; }
    .msg-bot .msg-bubble { background: #fff; border: 1px solid var(--border); color: var(--text); border-bottom-left-radius: 4px; }
    .msg-time { font-size: 0.72rem; color: var(--muted); margin-top: 3px; }
    .chat-form { display: flex; gap: 10px; }
    .chat-form input {
      flex: 1; padding: 10px 14px; border: 1px solid #cbd5e1; border-radius: 8px; font-size: 0.92rem;
    }
  `]
})
export class ChatbotComponent {
  private readonly api = inject(EbankApiService);
  readonly auth = inject(AuthService);

  query = '';
  loading = false;
  messages: ChatMessage[] = [
    {
      sender: 'bot',
      text: 'Bonjour ! Je suis l\'assistant IA E-Bank connecté aux microservices via MCP. Comment puis-je vous aider ?',
      time: new Date()
    }
  ];

  sendQuick(text: string): void {
    this.query = text;
    this.send();
  }

  send(): void {
    const q = this.query.trim();
    if (!q || this.loading) return;
    this.messages.push({ sender: 'user', text: q, time: new Date() });
    this.query = '';
    this.loading = true;

    this.api.chatWithBot(q, 'angular').subscribe({
      next: (reply) => {
        this.loading = false;
        this.messages.push({ sender: 'bot', text: reply, time: new Date() });
      },
      error: () => {
        this.loading = false;
        this.messages.push({
          sender: 'bot',
          text: 'Erreur de connexion à EBANK-BOT (vérifiez la Gateway 9999 et le service ebank-bot 8058).',
          time: new Date()
        });
      }
    });
  }
}
