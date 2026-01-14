import React, { useEffect } from 'react';
import { TextFormat } from 'react-jhipster';
import { Link, useParams } from 'react-router-dom';
import { Button, Col, Row } from 'reactstrap';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './transaction.reducer';

export const TransactionDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id));
  }, []);

  const transactionEntity = useAppSelector(state => state.transaction.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="transactionDetailsHeading">Transaction</h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">Translation missing for global.field.id</span>
          </dt>
          <dd>{transactionEntity.id}</dd>
          <dt>
            <span id="externalId">External Id</span>
          </dt>
          <dd>{transactionEntity.externalId}</dd>
          <dt>
            <span id="merchant">Merchant</span>
          </dt>
          <dd>{transactionEntity.merchant}</dd>
          <dt>
            <span id="amount">Amount</span>
          </dt>
          <dd>{transactionEntity.amount}</dd>
          <dt>
            <span id="paymentMethod">Payment Method</span>
          </dt>
          <dd>{transactionEntity.paymentMethod}</dd>
          <dt>
            <span id="status">Status</span>
          </dt>
          <dd>{transactionEntity.status}</dd>
          <dt>
            <span id="failureReason">Failure Reason</span>
          </dt>
          <dd>{transactionEntity.failureReason}</dd>
          <dt>
            <span id="isRecurring">Is Recurring</span>
          </dt>
          <dd>{transactionEntity.isRecurring ? 'true' : 'false'}</dd>
          <dt>
            <span id="createdAt">Created At</span>
          </dt>
          <dd>
            {transactionEntity.createdAt ? <TextFormat value={transactionEntity.createdAt} type="date" format={APP_DATE_FORMAT} /> : null}
          </dd>
          <dt>Installment Plan</dt>
          <dd>{transactionEntity.installmentPlan ? transactionEntity.installmentPlan.id : ''}</dd>
          <dt>Shipping</dt>
          <dd>{transactionEntity.shipping ? transactionEntity.shipping.id : ''}</dd>
          <dt>Subscription</dt>
          <dd>{transactionEntity.subscription ? transactionEntity.subscription.id : ''}</dd>
          <dt>Customer</dt>
          <dd>{transactionEntity.customer ? transactionEntity.customer.id : ''}</dd>
        </dl>
        <Button tag={Link} to="/transaction" replace color="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" /> <span className="d-none d-md-inline">Back</span>
        </Button>
        &nbsp;
        <Button tag={Link} to={`/transaction/${transactionEntity.id}/edit`} replace color="primary">
          <FontAwesomeIcon icon="pencil-alt" /> <span className="d-none d-md-inline">Edit</span>
        </Button>
      </Col>
    </Row>
  );
};

export default TransactionDetail;
