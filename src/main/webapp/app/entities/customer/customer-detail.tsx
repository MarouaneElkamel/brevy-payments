import React, { useEffect } from 'react';
import { TextFormat } from 'react-jhipster';
import { Link, useParams } from 'react-router-dom';
import { Button, Col, Row } from 'reactstrap';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_LOCAL_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './customer.reducer';

export const CustomerDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id));
  }, []);

  const customerEntity = useAppSelector(state => state.customer.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="customerDetailsHeading">Customer</h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">Translation missing for global.field.id</span>
          </dt>
          <dd>{customerEntity.id}</dd>
          <dt>
            <span id="externalId">External Id</span>
          </dt>
          <dd>{customerEntity.externalId}</dd>
          <dt>
            <span id="email">Email</span>
          </dt>
          <dd>{customerEntity.email}</dd>
          <dt>
            <span id="name">Name</span>
          </dt>
          <dd>{customerEntity.name}</dd>
          <dt>
            <span id="accountCreated">Account Created</span>
          </dt>
          <dd>
            {customerEntity.accountCreated ? (
              <TextFormat value={customerEntity.accountCreated} type="date" format={APP_LOCAL_DATE_FORMAT} />
            ) : null}
          </dd>
          <dt>
            <span id="lifetimeTransactions">Lifetime Transactions</span>
          </dt>
          <dd>{customerEntity.lifetimeTransactions}</dd>
          <dt>
            <span id="lifetimeSpend">Lifetime Spend</span>
          </dt>
          <dd>{customerEntity.lifetimeSpend}</dd>
          <dt>
            <span id="successfulPayments">Successful Payments</span>
          </dt>
          <dd>{customerEntity.successfulPayments}</dd>
          <dt>
            <span id="failedPayments">Failed Payments</span>
          </dt>
          <dd>{customerEntity.failedPayments}</dd>
          <dt>
            <span id="disputesFiled">Disputes Filed</span>
          </dt>
          <dd>{customerEntity.disputesFiled}</dd>
          <dt>
            <span id="disputesWon">Disputes Won</span>
          </dt>
          <dd>{customerEntity.disputesWon}</dd>
          <dt>
            <span id="currentInstallmentPlans">Current Installment Plans</span>
          </dt>
          <dd>{customerEntity.currentInstallmentPlans}</dd>
          <dt>
            <span id="riskScore">Risk Score</span>
          </dt>
          <dd>{customerEntity.riskScore}</dd>
          <dt>
            <span id="notes">Notes</span>
          </dt>
          <dd>{customerEntity.notes}</dd>
        </dl>
        <Button tag={Link} to="/customer" replace color="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" /> <span className="d-none d-md-inline">Back</span>
        </Button>
        &nbsp;
        <Button tag={Link} to={`/customer/${customerEntity.id}/edit`} replace color="primary">
          <FontAwesomeIcon icon="pencil-alt" /> <span className="d-none d-md-inline">Edit</span>
        </Button>
      </Col>
    </Row>
  );
};

export default CustomerDetail;
