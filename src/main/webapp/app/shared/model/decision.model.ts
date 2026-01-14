import dayjs from 'dayjs';

import { DecisionSource } from 'app/shared/model/enumerations/decision-source.model';
import { RecommendationAction } from 'app/shared/model/enumerations/recommendation-action.model';
import { TakenAction } from 'app/shared/model/enumerations/taken-action.model';

export interface IDecision {
  id?: number;
  decisionSource?: keyof typeof DecisionSource;
  finalAction?: keyof typeof TakenAction;
  originalAiRecommendation?: keyof typeof RecommendationAction | null;
  originalAiConfidence?: number | null;
  reasoning?: string | null;
  isHumanOverride?: boolean | null;
  decidedAt?: dayjs.Dayjs | null;
}

export const defaultValue: Readonly<IDecision> = {
  isHumanOverride: false,
};
