import dayjs from 'dayjs';

export interface IInstallmentPlan {
  id?: number;
  totalInstallments?: number | null;
  amountPerInstallment?: number | null;
  installmentsPaid?: number | null;
  nextDueDate?: dayjs.Dayjs | null;
}

export const defaultValue: Readonly<IInstallmentPlan> = {};
