import dayjs from 'dayjs';

import { ICustomer } from 'app/shared/model/customer.model';
import { IDecision } from 'app/shared/model/decision.model';
import { IssueStatus } from 'app/shared/model/enumerations/issue-status.model';
import { IssueType } from 'app/shared/model/enumerations/issue-type.model';
import { Priority } from 'app/shared/model/enumerations/priority.model';
import { RecommendationAction } from 'app/shared/model/enumerations/recommendation-action.model';
import { ITransaction } from 'app/shared/model/transaction.model';

export interface IIssue {
  id?: number;
  externalId?: string;
  type?: keyof typeof IssueType;
  status?: keyof typeof IssueStatus;
  priority?: keyof typeof Priority;
  amount?: number | null;
  merchant?: string | null;
  errorCode?: string | null;
  autoRetryCount?: number | null;
  isRecurring?: boolean | null;
  installmentNumber?: number | null;
  installmentsTotal?: number | null;
  amountDue?: number | null;
  daysOverdue?: number | null;
  reason?: string | null;
  daysSincePurchase?: number | null;
  isInstallmentPlan?: boolean | null;
  installmentsPaid?: number | null;
  aiRecommendation?: keyof typeof RecommendationAction | null;
  aiConfidence?: number | null;
  aiReasoning?: string | null;
  createdAt?: dayjs.Dayjs;
  updatedAt?: dayjs.Dayjs | null;
  decision?: IDecision | null;
  customer?: ICustomer | null;
  transaction?: ITransaction | null;
}

export const defaultValue: Readonly<IIssue> = {
  isRecurring: false,
  isInstallmentPlan: false,
};
