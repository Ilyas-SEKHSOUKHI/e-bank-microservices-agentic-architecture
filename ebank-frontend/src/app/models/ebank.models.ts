export type UserRole = 'CLIENT' | 'CONSEILLER';

export interface UserSession {
  role: UserRole;
  customerId?: number;
  name: string;
  email: string;
}

export interface Customer {
  id: number;
  name: string;
  email: string;
}

export interface BankAccount {
  id: string;
  createAt: string;
  balance: number;
  type: string;
  customerId: number;
  customer?: Customer;
}

export interface AccountOperation {
  id: number;
  accountId: string;
  operationDate: string;
  amount: number;
  type: 'DEBIT' | 'CREDIT';
  description: string;
}

export interface CreditRequest {
  id: number;
  reference: string;
  customerId: number;
  amount: number;
  duration: number;
  type: string;
  status: 'EN_ATTENTE' | 'ACCEPTEE' | 'REFUSEE' | string;
  channel: 'ANGULAR' | 'TELEGRAM' | string;
  decisionReason?: string;
  createdAt: string;
  decidedAt?: string;
}

export interface CreditStats {
  totalCount: number;
  pendingCount: number;
  acceptedCount: number;
  refusedCount: number;
  angularCount: number;
  telegramCount: number;
  averageDecisionDelayHours: number;
  averageDecisionDelayMinutes: number;
  fromDate?: string;
  toDate?: string;
}

export interface TelegramLinkStatus {
  linked: boolean;
  customerId: number;
  customerName?: string;
  telegramChatId?: string;
  telegramUsername?: string;
  linkedAt?: string;
}

export interface TelegramLinkGenerated {
  id: number;
  customerId: number;
  customerName: string;
  linkCode: string;
  expiresAt: string;
  linked: boolean;
}

/** Statistiques Kafka Streams d'un compte sur une période (analytics-service). */
export interface AccountStats {
  period: string;
  accountId: string;
  count: number;
  debits: number;
  credits: number;
}

export interface StatementOperationLine {
  id: number;
  sourceOperationId: number;
  operationDate: string;
  type: 'DEBIT' | 'CREDIT' | string;
  amount: number;
  description: string;
}

export interface MonthlyStatement {
  id: number;
  accountId: string;
  customerId: number;
  accountType: string;
  statementMonth: string;
  openingBalance: number;
  closingBalance: number;
  totalCredits: number;
  totalDebits: number;
  operationCount: number;
  generatedAt: string;
  operations: StatementOperationLine[];
}

export interface BatchGenerationResponse {
  month: string;
  jobStatus: string;
  jobExecutionId: number;
  readCount: number;
  createdCount: number;
  skippedDuplicatesCount: number;
  totalStatementsForMonth: number;
}
