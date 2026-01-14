import React, { useEffect } from 'react';
import { TextFormat } from 'react-jhipster';
import { Link, useParams } from 'react-router-dom';
import { Button, Col, Row } from 'reactstrap';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './status-history.reducer';

export const StatusHistoryDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id));
  }, []);

  const statusHistoryEntity = useAppSelector(state => state.statusHistory.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="statusHistoryDetailsHeading">Status History</h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">Translation missing for global.field.id</span>
          </dt>
          <dd>{statusHistoryEntity.id}</dd>
          <dt>
            <span id="previousStatus">Previous Status</span>
          </dt>
          <dd>{statusHistoryEntity.previousStatus}</dd>
          <dt>
            <span id="newStatus">New Status</span>
          </dt>
          <dd>{statusHistoryEntity.newStatus}</dd>
          <dt>
            <span id="changedAt">Changed At</span>
          </dt>
          <dd>
            {statusHistoryEntity.changedAt ? (
              <TextFormat value={statusHistoryEntity.changedAt} type="date" format={APP_DATE_FORMAT} />
            ) : null}
          </dd>
          <dt>
            <span id="transitionNote">Transition Note</span>
          </dt>
          <dd>{statusHistoryEntity.transitionNote}</dd>
          <dt>Issue</dt>
          <dd>{statusHistoryEntity.issue ? statusHistoryEntity.issue.id : ''}</dd>
        </dl>
        <Button tag={Link} to="/status-history" replace color="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" /> <span className="d-none d-md-inline">Back</span>
        </Button>
        &nbsp;
        <Button tag={Link} to={`/status-history/${statusHistoryEntity.id}/edit`} replace color="primary">
          <FontAwesomeIcon icon="pencil-alt" /> <span className="d-none d-md-inline">Edit</span>
        </Button>
      </Col>
    </Row>
  );
};

export default StatusHistoryDetail;
