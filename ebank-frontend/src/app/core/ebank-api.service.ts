import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  AccountOperation,
  BankAccount,
  BatchGenerationResponse,
  CreditRequest,
  CreditStats,
  Customer,
  MonthlyStatement,
  TelegramLinkGenerated,
  TelegramLinkStatus
} from '../models/ebank.models';

@Injectable({ providedIn: 'root' })
export class EbankApiService {
  private readonly gw = environment.gatewayUrl;

  constructor(private readonly http: HttpClient) {}

  // --- CUSTOMER-SERVICE ---
  getCustomers(): Observable<Customer[]> {
    return this.http.get<Customer[]>(`${this.gw}/CUSTOMER-SERVICE/customers`);
  }

  createCustomer(payload: { name: string; email: string }): Observable<Customer> {
    return this.http.post<Customer>(`${this.gw}/CUSTOMER-SERVICE/customers`, payload);
  }

  // --- EBANK-SERVICE ---
  getAllAccounts(): Observable<BankAccount[]> {
    return this.http.get<BankAccount[]>(`${this.gw}/EBANK-SERVICE/accounts`);
  }

  getCustomerAccounts(customerId: number): Observable<BankAccount[]> {
    return this.http.get<BankAccount[]>(`${this.gw}/EBANK-SERVICE/accounts/customer/${customerId}`);
  }

  createAccount(payload: { customerId: number; type: string; balance: number }): Observable<BankAccount> {
    return this.http.post<BankAccount>(`${this.gw}/EBANK-SERVICE/accounts`, payload);
  }

  getAccountOperations(accountId: string, month?: string): Observable<AccountOperation[]> {
    let params = new HttpParams();
    if (month) params = params.set('month', month);
    return this.http.get<AccountOperation[]>(`${this.gw}/EBANK-SERVICE/accounts/${accountId}/operations`, { params });
  }

  recordOperation(accountId: string, payload: { type: 'DEBIT' | 'CREDIT'; amount: number; description: string }): Observable<AccountOperation> {
    return this.http.post<AccountOperation>(`${this.gw}/EBANK-SERVICE/accounts/${accountId}/operations`, payload);
  }

  getOperationsByMonth(month: string): Observable<AccountOperation[]> {
    const params = new HttpParams().set('month', month);
    return this.http.get<AccountOperation[]>(`${this.gw}/EBANK-SERVICE/operations`, { params });
  }

  // --- CREDIT-SERVICE ---
  getAllCredits(from?: string, to?: string, status?: string): Observable<CreditRequest[]> {
    let params = new HttpParams();
    if (from) params = params.set('from', from);
    if (to) params = params.set('to', to);
    if (status) params = params.set('status', status);
    return this.http.get<CreditRequest[]>(`${this.gw}/CREDIT-SERVICE/credits`, { params });
  }

  getCustomerCredits(customerId: number): Observable<CreditRequest[]> {
    return this.http.get<CreditRequest[]>(`${this.gw}/CREDIT-SERVICE/credits/customer/${customerId}`);
  }

  submitCredit(payload: { customerId: number; amount: number; duration: number; type: string }): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(`${this.gw}/CREDIT-SERVICE/credits`, {
      ...payload,
      channel: 'ANGULAR'
    });
  }

  decideCredit(id: number, status: 'ACCEPTEE' | 'REFUSEE', reason: string): Observable<CreditRequest> {
    return this.http.patch<CreditRequest>(`${this.gw}/CREDIT-SERVICE/credits/${id}/decision`, { status, reason });
  }

  getCreditStats(from?: string, to?: string): Observable<CreditStats> {
    let params = new HttpParams();
    if (from) params = params.set('from', from);
    if (to) params = params.set('to', to);
    return this.http.get<CreditStats>(`${this.gw}/CREDIT-SERVICE/credits/stats`, { params });
  }

  // --- TELEGRAM LINKING ---
  getTelegramLinkStatus(customerId: number): Observable<TelegramLinkStatus> {
    return this.http.get<TelegramLinkStatus>(`${this.gw}/CREDIT-SERVICE/telegram-links/customer/${customerId}`);
  }

  generateTelegramLink(customerId: number, customerName: string): Observable<TelegramLinkGenerated> {
    return this.http.post<TelegramLinkGenerated>(`${this.gw}/CREDIT-SERVICE/telegram-links/generate`, {
      customerId,
      customerName
    });
  }

  unlinkTelegram(customerId: number): Observable<void> {
    return this.http.delete<void>(`${this.gw}/CREDIT-SERVICE/telegram-links/customer/${customerId}`);
  }

  // --- RELEVES-SERVICE (SPRING BATCH) ---
  generateMonthlyStatements(month: string): Observable<BatchGenerationResponse> {
    const params = new HttpParams().set('month', month);
    return this.http.post<BatchGenerationResponse>(`${this.gw}/RELEVES-SERVICE/statements/generate`, null, { params });
  }

  getAllStatements(month?: string): Observable<MonthlyStatement[]> {
    let params = new HttpParams();
    if (month) params = params.set('month', month);
    return this.http.get<MonthlyStatement[]>(`${this.gw}/RELEVES-SERVICE/statements`, { params });
  }

  getCustomerStatements(customerId: number, month?: string): Observable<MonthlyStatement[]> {
    let params = new HttpParams();
    if (month) params = params.set('month', month);
    return this.http.get<MonthlyStatement[]>(`${this.gw}/RELEVES-SERVICE/statements/customer/${customerId}`, { params });
  }

  downloadStatement(id: number, format: 'pdf' | 'csv' = 'pdf'): Observable<Blob> {
    const params = new HttpParams().set('format', format);
    return this.http.get(`${this.gw}/RELEVES-SERVICE/statements/${id}/download`, {
      params,
      responseType: 'blob'
    });
  }

  // --- EBANK-BOT (SPRING AI + MCP) ---
  chatWithBot(query: string, conversationId: string): Observable<string> {
    const params = new HttpParams()
      .set('query', query)
      .set('conversationId', conversationId);
    return this.http.get(`${this.gw}/EBANK-BOT/chat`, {
      params,
      responseType: 'text'
    });
  }

  // --- ANALYTICS SERVICE (KAFKA STREAMS, OPTIONAL) ---
  getKafkaAnalytics(): Observable<unknown> {
    return this.http.get(`${this.gw}/DATA-ANALYTICS-SERVICE/analytics`);
  }
}
