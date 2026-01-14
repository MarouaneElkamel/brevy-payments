import React, { useEffect } from 'react';
import { TextFormat } from 'react-jhipster';
import { Link, useParams } from 'react-router-dom';
import { Button, Col, Row } from 'reactstrap';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './decision.reducer';

export const DecisionDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id));
  }, []);

  const decisionEntity = useAppSelector(state => state.decision.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="decisionDetailsHeading">Decision</h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">Translation missing for global.field.id</span>
          </dt>
          <dd>{decisionEntity.id}</dd>
          <dt>
            <span id="decisionSource">Decision Source</span>
          </dt>
          <dd>{decisionEntity.decisionSource}</dd>
          <dt>
            <span id="finalAction">Final Action</span>
          </dt>
          <dd>{decisionEntity.finalAction}</dd>
          <dt>
            <span id="originalAiRecommendation">Original Ai Recommendation</span>
          </dt>
          <dd>{decisionEntity.originalAiRecommendation}</dd>
          <dt>
            <span id="originalAiConfidence">Original Ai Confidence</span>
          </dt>
          <dd>{decisionEntity.originalAiConfidence}</dd>
          <dt>
            <span id="reasoning">Reasoning</span>
          </dt>
          <dd>{decisionEntity.reasoning}</dd>
          <dt>
            <span id="isHumanOverride">Is Human Override</span>
          </dt>
          <dd>{decisionEntity.isHumanOverride ? 'true' : 'false'}</dd>
          <dt>
            <span id="decidedAt">Decided At</span>
          </dt>
          <dd>{decisionEntity.decidedAt ? <TextFormat value={decisionEntity.decidedAt} type="date" format={APP_DATE_FORMAT} /> : null}</dd>
        </dl>
        <Button tag={Link} to="/decision" replace color="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" /> <span className="d-none d-md-inline">Back</span>
        </Button>
        &nbsp;
        <Button tag={Link} to={`/decision/${decisionEntity.id}/edit`} replace color="primary">
          <FontAwesomeIcon icon="pencil-alt" /> <span className="d-none d-md-inline">Edit</span>
        </Button>
      </Col>
    </Row>
  );
};

export default DecisionDetail;
