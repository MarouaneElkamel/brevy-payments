import dayjs from 'dayjs';

import { RiskScore } from 'app/shared/model/enumerations/risk-score.model';

export interface ICustomer {
  id?: number;
  externalId?: string;
  email?: string;
  name?: string | null;
  accountCreated?: dayjs.Dayjs | null;
  lifetimeTransactions?: number | null;
  lifetimeSpend?: number | null;
  successfulPayments?: number | null;
  failedPayments?: number | null;
  disputesFiled?: number | null;
  disputesWon?: number | null;
  currentInstallmentPlans?: number | null;
  riskScore?: keyof typeof RiskScore | null;
  notes?: string | null;
}

export const defaultValue: Readonly<ICustomer> = {};
