import React, { useEffect } from 'react';
import { ValidatedField, ValidatedForm } from 'react-jhipster';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Button, Col, Row } from 'reactstrap';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { DecisionSource } from 'app/shared/model/enumerations/decision-source.model';
import { RecommendationAction } from 'app/shared/model/enumerations/recommendation-action.model';
import { TakenAction } from 'app/shared/model/enumerations/taken-action.model';
import { convertDateTimeFromServer, convertDateTimeToServer, displayDefaultDateTime } from 'app/shared/util/date-utils';

import { createEntity, getEntity, reset, updateEntity } from './decision.reducer';

export const DecisionUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const decisionEntity = useAppSelector(state => state.decision.entity);
  const loading = useAppSelector(state => state.decision.loading);
  const updating = useAppSelector(state => state.decision.updating);
  const updateSuccess = useAppSelector(state => state.decision.updateSuccess);
  const decisionSourceValues = Object.keys(DecisionSource);
  const takenActionValues = Object.keys(TakenAction);
  const recommendationActionValues = Object.keys(RecommendationAction);

  const handleClose = () => {
    navigate(`/decision${location.search}`);
  };

  useEffect(() => {
    if (isNew) {
      dispatch(reset());
    } else {
      dispatch(getEntity(id));
    }
  }, []);

  useEffect(() => {
    if (updateSuccess) {
      handleClose();
    }
  }, [updateSuccess]);

  const saveEntity = values => {
    if (values.id !== undefined && typeof values.id !== 'number') {
      values.id = Number(values.id);
    }
    if (values.originalAiConfidence !== undefined && typeof values.originalAiConfidence !== 'number') {
      values.originalAiConfidence = Number(values.originalAiConfidence);
    }
    values.decidedAt = convertDateTimeToServer(values.decidedAt);

    const entity = {
      ...decisionEntity,
      ...values,
    };

    if (isNew) {
      dispatch(createEntity(entity));
    } else {
      dispatch(updateEntity(entity));
    }
  };

  const defaultValues = () =>
    isNew
      ? {
          decidedAt: displayDefaultDateTime(),
        }
      : {
          decisionSource: 'AI',
          finalAction: 'RETRY_PAYMENT',
          originalAiRecommendation: 'AUTO_RESOLVE',
          ...decisionEntity,
          decidedAt: convertDateTimeFromServer(decisionEntity.decidedAt),
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="brevyPaymentsApp.decision.home.createOrEditLabel" data-cy="DecisionCreateUpdateHeading">
            Create or edit a Decision
          </h2>
        </Col>
      </Row>
      <Row className="justify-content-center">
        <Col md="8">
          {loading ? (
            <p>Loading...</p>
          ) : (
            <ValidatedForm defaultValues={defaultValues()} onSubmit={saveEntity}>
              {!isNew && (
                <ValidatedField
                  name="id"
                  required
                  readOnly
                  id="decision-id"
                  label="Translation missing for global.field.id"
                  validate={{ required: true }}
                />
              )}
              <ValidatedField
                label="Decision Source"
                id="decision-decisionSource"
                name="decisionSource"
                data-cy="decisionSource"
                type="select"
              >
                {decisionSourceValues.map(decisionSource => (
                  <option value={decisionSource} key={decisionSource}>
                    {decisionSource}
                  </option>
                ))}
              </ValidatedField>
              <ValidatedField label="Final Action" id="decision-finalAction" name="finalAction" data-cy="finalAction" type="select">
                {takenActionValues.map(takenAction => (
                  <option value={takenAction} key={takenAction}>
                    {takenAction}
                  </option>
                ))}
              </ValidatedField>
              <ValidatedField
                label="Original Ai Recommendation"
                id="decision-originalAiRecommendation"
                name="originalAiRecommendation"
                data-cy="originalAiRecommendation"
                type="select"
              >
                {recommendationActionValues.map(recommendationAction => (
                  <option value={recommendationAction} key={recommendationAction}>
                    {recommendationAction}
                  </option>
                ))}
              </ValidatedField>
              <ValidatedField
                label="Original Ai Confidence"
                id="decision-originalAiConfidence"
                name="originalAiConfidence"
                data-cy="originalAiConfidence"
                type="text"
              />
              <ValidatedField label="Reasoning" id="decision-reasoning" name="reasoning" data-cy="reasoning" type="textarea" />
              <ValidatedField
                label="Is Human Override"
                id="decision-isHumanOverride"
                name="isHumanOverride"
                data-cy="isHumanOverride"
                check
                type="checkbox"
              />
              <ValidatedField
                label="Decided At"
                id="decision-decidedAt"
                name="decidedAt"
                data-cy="decidedAt"
                type="datetime-local"
                placeholder="YYYY-MM-DD HH:mm"
              />
              <Button tag={Link} id="cancel-save" data-cy="entityCreateCancelButton" to="/decision" replace color="info">
                <FontAwesomeIcon icon="arrow-left" />
                &nbsp;
                <span className="d-none d-md-inline">Back</span>
              </Button>
              &nbsp;
              <Button color="primary" id="save-entity" data-cy="entityCreateSaveButton" type="submit" disabled={updating}>
                <FontAwesomeIcon icon="save" />
                &nbsp; Save
              </Button>
            </ValidatedForm>
          )}
        </Col>
      </Row>
    </div>
  );
};

export default DecisionUpdate;
