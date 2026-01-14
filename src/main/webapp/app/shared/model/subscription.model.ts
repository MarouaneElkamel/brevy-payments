import dayjs from 'dayjs';

export interface ISubscription {
  id?: number;
  externalId?: string | null;
  monthsActive?: number | null;
  monthlyAmount?: number | null;
  nextBoxShipsDate?: dayjs.Dayjs | null;
  status?: string | null;
}

export const defaultValue: Readonly<ISubscription> = {};
