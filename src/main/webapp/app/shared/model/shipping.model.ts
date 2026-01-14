import dayjs from 'dayjs';

export interface IShipping {
  id?: number;
  carrier?: string | null;
  trackingNumber?: string | null;
  status?: string | null;
  estimatedDelivery?: dayjs.Dayjs | null;
  lastUpdate?: dayjs.Dayjs | null;
  lastLocation?: string | null;
}

export const defaultValue: Readonly<IShipping> = {};
