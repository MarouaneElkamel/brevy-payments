import dayjs from 'dayjs';

import { IssueStatus } from 'app/shared/model/enumerations/issue-status.model';
import { IIssue } from 'app/shared/model/issue.model';

export interface IStatusHistory {
  id?: number;
  previousStatus?: keyof typeof IssueStatus | null;
  newStatus?: keyof typeof IssueStatus | null;
  changedAt?: dayjs.Dayjs | null;
  transitionNote?: string | null;
  issue?: IIssue | null;
}

export const defaultValue: Readonly<IStatusHistory> = {};
