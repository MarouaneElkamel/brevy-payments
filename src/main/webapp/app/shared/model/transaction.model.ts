import dayjs from 'dayjs';

import { ICustomer } from 'app/shared/model/customer.model';
import { IInstallmentPlan } from 'app/shared/model/installment-plan.model';
import { IShipping } from 'app/shared/model/shipping.model';
import { ISubscription } from 'app/shared/model/subscription.model';

export interface ITransaction {
  id?: number;
  externalId?: string;
  merchant?: string | null;
  amount?: number | null;
  paymentMethod?: string | null;
  status?: string | null;
  failureReason?: string | null;
  isRecurring?: boolean | null;
  createdAt?: dayjs.Dayjs | null;
  installmentPlan?: IInstallmentPlan | null;
  shipping?: IShipping | null;
  subscription?: ISubscription | null;
  customer?: ICustomer | null;
}

export const defaultValue: Readonly<ITransaction> = {
  isRecurring: false,
};
