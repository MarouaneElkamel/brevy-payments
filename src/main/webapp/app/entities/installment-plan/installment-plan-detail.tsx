import React, { useEffect } from 'react';
import { TextFormat } from 'react-jhipster';
import { Link, useParams } from 'react-router-dom';
import { Button, Col, Row } from 'reactstrap';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_LOCAL_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './installment-plan.reducer';

export const InstallmentPlanDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id));
  }, []);

  const installmentPlanEntity = useAppSelector(state => state.installmentPlan.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="installmentPlanDetailsHeading">Installment Plan</h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">Translation missing for global.field.id</span>
          </dt>
          <dd>{installmentPlanEntity.id}</dd>
          <dt>
            <span id="totalInstallments">Total Installments</span>
          </dt>
          <dd>{installmentPlanEntity.totalInstallments}</dd>
          <dt>
            <span id="amountPerInstallment">Amount Per Installment</span>
          </dt>
          <dd>{installmentPlanEntity.amountPerInstallment}</dd>
          <dt>
            <span id="installmentsPaid">Installments Paid</span>
          </dt>
          <dd>{installmentPlanEntity.installmentsPaid}</dd>
          <dt>
            <span id="nextDueDate">Next Due Date</span>
          </dt>
          <dd>
            {installmentPlanEntity.nextDueDate ? (
              <TextFormat value={installmentPlanEntity.nextDueDate} type="date" format={APP_LOCAL_DATE_FORMAT} />
            ) : null}
          </dd>
        </dl>
        <Button tag={Link} to="/installment-plan" replace color="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" /> <span className="d-none d-md-inline">Back</span>
        </Button>
        &nbsp;
        <Button tag={Link} to={`/installment-plan/${installmentPlanEntity.id}/edit`} replace color="primary">
          <FontAwesomeIcon icon="pencil-alt" /> <span className="d-none d-md-inline">Edit</span>
        </Button>
      </Col>
    </Row>
  );
};

export default InstallmentPlanDetail;
