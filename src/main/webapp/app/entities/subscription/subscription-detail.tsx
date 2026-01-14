import React, { useEffect } from 'react';
import { TextFormat } from 'react-jhipster';
import { Link, useParams } from 'react-router-dom';
import { Button, Col, Row } from 'reactstrap';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_LOCAL_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './subscription.reducer';

export const SubscriptionDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id));
  }, []);

  const subscriptionEntity = useAppSelector(state => state.subscription.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="subscriptionDetailsHeading">Subscription</h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">Translation missing for global.field.id</span>
          </dt>
          <dd>{subscriptionEntity.id}</dd>
          <dt>
            <span id="externalId">External Id</span>
          </dt>
          <dd>{subscriptionEntity.externalId}</dd>
          <dt>
            <span id="monthsActive">Months Active</span>
          </dt>
          <dd>{subscriptionEntity.monthsActive}</dd>
          <dt>
            <span id="monthlyAmount">Monthly Amount</span>
          </dt>
          <dd>{subscriptionEntity.monthlyAmount}</dd>
          <dt>
            <span id="nextBoxShipsDate">Next Box Ships Date</span>
          </dt>
          <dd>
            {subscriptionEntity.nextBoxShipsDate ? (
              <TextFormat value={subscriptionEntity.nextBoxShipsDate} type="date" format={APP_LOCAL_DATE_FORMAT} />
            ) : null}
          </dd>
          <dt>
            <span id="status">Status</span>
          </dt>
          <dd>{subscriptionEntity.status}</dd>
        </dl>
        <Button tag={Link} to="/subscription" replace color="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" /> <span className="d-none d-md-inline">Back</span>
        </Button>
        &nbsp;
        <Button tag={Link} to={`/subscription/${subscriptionEntity.id}/edit`} replace color="primary">
          <FontAwesomeIcon icon="pencil-alt" /> <span className="d-none d-md-inline">Edit</span>
        </Button>
      </Col>
    </Row>
  );
};

export default SubscriptionDetail;
