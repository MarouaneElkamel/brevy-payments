import React, { useEffect } from 'react';
import { TextFormat } from 'react-jhipster';
import { Link, useParams } from 'react-router-dom';
import { Button, Col, Row } from 'reactstrap';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './issue.reducer';

export const IssueDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id));
  }, []);

  const issueEntity = useAppSelector(state => state.issue.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="issueDetailsHeading">Issue</h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">Translation missing for global.field.id</span>
          </dt>
          <dd>{issueEntity.id}</dd>
          <dt>
            <span id="externalId">External Id</span>
          </dt>
          <dd>{issueEntity.externalId}</dd>
          <dt>
            <span id="type">Type</span>
          </dt>
          <dd>{issueEntity.type}</dd>
          <dt>
            <span id="status">Status</span>
          </dt>
          <dd>{issueEntity.status}</dd>
          <dt>
            <span id="priority">Priority</span>
          </dt>
          <dd>{issueEntity.priority}</dd>
          <dt>
            <span id="amount">Amount</span>
          </dt>
          <dd>{issueEntity.amount}</dd>
          <dt>
            <span id="merchant">Merchant</span>
          </dt>
          <dd>{issueEntity.merchant}</dd>
          <dt>
            <span id="errorCode">Error Code</span>
          </dt>
          <dd>{issueEntity.errorCode}</dd>
          <dt>
            <span id="autoRetryCount">Auto Retry Count</span>
          </dt>
          <dd>{issueEntity.autoRetryCount}</dd>
          <dt>
            <span id="isRecurring">Is Recurring</span>
          </dt>
          <dd>{issueEntity.isRecurring ? 'true' : 'false'}</dd>
          <dt>
            <span id="installmentNumber">Installment Number</span>
          </dt>
          <dd>{issueEntity.installmentNumber}</dd>
          <dt>
            <span id="installmentsTotal">Installments Total</span>
          </dt>
          <dd>{issueEntity.installmentsTotal}</dd>
          <dt>
            <span id="amountDue">Amount Due</span>
          </dt>
          <dd>{issueEntity.amountDue}</dd>
          <dt>
            <span id="daysOverdue">Days Overdue</span>
          </dt>
          <dd>{issueEntity.daysOverdue}</dd>
          <dt>
            <span id="reason">Reason</span>
          </dt>
          <dd>{issueEntity.reason}</dd>
          <dt>
            <span id="daysSincePurchase">Days Since Purchase</span>
          </dt>
          <dd>{issueEntity.daysSincePurchase}</dd>
          <dt>
            <span id="isInstallmentPlan">Is Installment Plan</span>
          </dt>
          <dd>{issueEntity.isInstallmentPlan ? 'true' : 'false'}</dd>
          <dt>
            <span id="installmentsPaid">Installments Paid</span>
          </dt>
          <dd>{issueEntity.installmentsPaid}</dd>
          <dt>
            <span id="aiRecommendation">Ai Recommendation</span>
          </dt>
          <dd>{issueEntity.aiRecommendation}</dd>
          <dt>
            <span id="aiConfidence">Ai Confidence</span>
          </dt>
          <dd>{issueEntity.aiConfidence}</dd>
          <dt>
            <span id="aiReasoning">Ai Reasoning</span>
          </dt>
          <dd>{issueEntity.aiReasoning}</dd>
          <dt>
            <span id="createdAt">Created At</span>
          </dt>
          <dd>{issueEntity.createdAt ? <TextFormat value={issueEntity.createdAt} type="date" format={APP_DATE_FORMAT} /> : null}</dd>
          <dt>
            <span id="updatedAt">Updated At</span>
          </dt>
          <dd>{issueEntity.updatedAt ? <TextFormat value={issueEntity.updatedAt} type="date" format={APP_DATE_FORMAT} /> : null}</dd>
          <dt>Decision</dt>
          <dd>{issueEntity.decision ? issueEntity.decision.id : ''}</dd>
          <dt>Customer</dt>
          <dd>{issueEntity.customer ? issueEntity.customer.id : ''}</dd>
          <dt>Transaction</dt>
          <dd>{issueEntity.transaction ? issueEntity.transaction.id : ''}</dd>
        </dl>
        <Button tag={Link} to="/issue" replace color="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" /> <span className="d-none d-md-inline">Back</span>
        </Button>
        &nbsp;
        <Button tag={Link} to={`/issue/${issueEntity.id}/edit`} replace color="primary">
          <FontAwesomeIcon icon="pencil-alt" /> <span className="d-none d-md-inline">Edit</span>
        </Button>
        {issueEntity.status === 'HUMAN_REVIEW_REQUIRED' &&
          (!issueEntity.decision || (issueEntity.decision && !issueEntity.decision.isHumanOverride)) && (
            <>
              &nbsp;
              <Button tag={Link} to={`/issue/${issueEntity.id}/review`} replace color="success" data-cy="entityReviewButton">
                <FontAwesomeIcon icon="clipboard-check" />
                <span className="d-none d-md-inline">{issueEntity.decision ? 'Override AI Decision' : 'Submit Review'}</span>
              </Button>
            </>
          )}
      </Col>
    </Row>
  );
};

export default IssueDetail;
