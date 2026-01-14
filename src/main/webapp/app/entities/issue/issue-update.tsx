import React, { useEffect } from 'react';
import { ValidatedField, ValidatedForm } from 'react-jhipster';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Button, Col, Row } from 'reactstrap';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { getEntities as getCustomers } from 'app/entities/customer/customer.reducer';
import { getEntities as getDecisions } from 'app/entities/decision/decision.reducer';
import { getEntities as getTransactions } from 'app/entities/transaction/transaction.reducer';
import { IssueStatus } from 'app/shared/model/enumerations/issue-status.model';
import { IssueType } from 'app/shared/model/enumerations/issue-type.model';
import { Priority } from 'app/shared/model/enumerations/priority.model';
import { RecommendationAction } from 'app/shared/model/enumerations/recommendation-action.model';
import { convertDateTimeFromServer, convertDateTimeToServer, displayDefaultDateTime } from 'app/shared/util/date-utils';

import { createEntity, getEntity, reset, updateEntity } from './issue.reducer';

export const IssueUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const decisions = useAppSelector(state => state.decision.entities);
  const customers = useAppSelector(state => state.customer.entities);
  const transactions = useAppSelector(state => state.transaction.entities);
  const issueEntity = useAppSelector(state => state.issue.entity);
  const loading = useAppSelector(state => state.issue.loading);
  const updating = useAppSelector(state => state.issue.updating);
  const updateSuccess = useAppSelector(state => state.issue.updateSuccess);
  const issueTypeValues = Object.keys(IssueType);
  const issueStatusValues = Object.keys(IssueStatus);
  const priorityValues = Object.keys(Priority);
  const recommendationActionValues = Object.keys(RecommendationAction);

  const handleClose = () => {
    navigate(`/issue${location.search}`);
  };

  useEffect(() => {
    if (isNew) {
      dispatch(reset());
    } else {
      dispatch(getEntity(id));
    }

    dispatch(getDecisions({}));
    dispatch(getCustomers({}));
    dispatch(getTransactions({}));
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
    if (values.amount !== undefined && typeof values.amount !== 'number') {
      values.amount = Number(values.amount);
    }
    if (values.autoRetryCount !== undefined && typeof values.autoRetryCount !== 'number') {
      values.autoRetryCount = Number(values.autoRetryCount);
    }
    if (values.installmentNumber !== undefined && typeof values.installmentNumber !== 'number') {
      values.installmentNumber = Number(values.installmentNumber);
    }
    if (values.installmentsTotal !== undefined && typeof values.installmentsTotal !== 'number') {
      values.installmentsTotal = Number(values.installmentsTotal);
    }
    if (values.amountDue !== undefined && typeof values.amountDue !== 'number') {
      values.amountDue = Number(values.amountDue);
    }
    if (values.daysOverdue !== undefined && typeof values.daysOverdue !== 'number') {
      values.daysOverdue = Number(values.daysOverdue);
    }
    if (values.daysSincePurchase !== undefined && typeof values.daysSincePurchase !== 'number') {
      values.daysSincePurchase = Number(values.daysSincePurchase);
    }
    if (values.installmentsPaid !== undefined && typeof values.installmentsPaid !== 'number') {
      values.installmentsPaid = Number(values.installmentsPaid);
    }
    if (values.aiConfidence !== undefined && typeof values.aiConfidence !== 'number') {
      values.aiConfidence = Number(values.aiConfidence);
    }
    values.createdAt = convertDateTimeToServer(values.createdAt);
    values.updatedAt = convertDateTimeToServer(values.updatedAt);

    const entity = {
      ...issueEntity,
      ...values,
      decision: decisions.find(it => it.id.toString() === values.decision?.toString()),
      customer: customers.find(it => it.id.toString() === values.customer?.toString()),
      transaction: transactions.find(it => it.id.toString() === values.transaction?.toString()),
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
          createdAt: displayDefaultDateTime(),
          updatedAt: displayDefaultDateTime(),
        }
      : {
          type: 'DECLINE',
          status: 'PENDING',
          priority: 'LOW',
          aiRecommendation: 'AUTO_RESOLVE',
          ...issueEntity,
          createdAt: convertDateTimeFromServer(issueEntity.createdAt),
          updatedAt: convertDateTimeFromServer(issueEntity.updatedAt),
          decision: issueEntity?.decision?.id,
          customer: issueEntity?.customer?.id,
          transaction: issueEntity?.transaction?.id,
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="brevyPaymentsApp.issue.home.createOrEditLabel" data-cy="IssueCreateUpdateHeading">
            Create or edit a Issue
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
                  id="issue-id"
                  label="Translation missing for global.field.id"
                  validate={{ required: true }}
                />
              )}
              <ValidatedField
                label="External Id"
                id="issue-externalId"
                name="externalId"
                data-cy="externalId"
                type="text"
                validate={{
                  required: { value: true, message: 'Translation missing for entity.validation.required' },
                }}
              />
              <ValidatedField label="Type" id="issue-type" name="type" data-cy="type" type="select">
                {issueTypeValues.map(issueType => (
                  <option value={issueType} key={issueType}>
                    {issueType}
                  </option>
                ))}
              </ValidatedField>
              <ValidatedField label="Status" id="issue-status" name="status" data-cy="status" type="select">
                {issueStatusValues.map(issueStatus => (
                  <option value={issueStatus} key={issueStatus}>
                    {issueStatus}
                  </option>
                ))}
              </ValidatedField>
              <ValidatedField label="Priority" id="issue-priority" name="priority" data-cy="priority" type="select">
                {priorityValues.map(priority => (
                  <option value={priority} key={priority}>
                    {priority}
                  </option>
                ))}
              </ValidatedField>
              <ValidatedField label="Amount" id="issue-amount" name="amount" data-cy="amount" type="text" />
              <ValidatedField label="Merchant" id="issue-merchant" name="merchant" data-cy="merchant" type="text" />
              <ValidatedField label="Error Code" id="issue-errorCode" name="errorCode" data-cy="errorCode" type="text" />
              <ValidatedField
                label="Auto Retry Count"
                id="issue-autoRetryCount"
                name="autoRetryCount"
                data-cy="autoRetryCount"
                type="text"
              />
              <ValidatedField label="Is Recurring" id="issue-isRecurring" name="isRecurring" data-cy="isRecurring" check type="checkbox" />
              <ValidatedField
                label="Installment Number"
                id="issue-installmentNumber"
                name="installmentNumber"
                data-cy="installmentNumber"
                type="text"
              />
              <ValidatedField
                label="Installments Total"
                id="issue-installmentsTotal"
                name="installmentsTotal"
                data-cy="installmentsTotal"
                type="text"
              />
              <ValidatedField label="Amount Due" id="issue-amountDue" name="amountDue" data-cy="amountDue" type="text" />
              <ValidatedField label="Days Overdue" id="issue-daysOverdue" name="daysOverdue" data-cy="daysOverdue" type="text" />
              <ValidatedField label="Reason" id="issue-reason" name="reason" data-cy="reason" type="text" />
              <ValidatedField
                label="Days Since Purchase"
                id="issue-daysSincePurchase"
                name="daysSincePurchase"
                data-cy="daysSincePurchase"
                type="text"
              />
              <ValidatedField
                label="Is Installment Plan"
                id="issue-isInstallmentPlan"
                name="isInstallmentPlan"
                data-cy="isInstallmentPlan"
                check
                type="checkbox"
              />
              <ValidatedField
                label="Installments Paid"
                id="issue-installmentsPaid"
                name="installmentsPaid"
                data-cy="installmentsPaid"
                type="text"
              />
              <ValidatedField
                label="Ai Recommendation"
                id="issue-aiRecommendation"
                name="aiRecommendation"
                data-cy="aiRecommendation"
                type="select"
              >
                {recommendationActionValues.map(recommendationAction => (
                  <option value={recommendationAction} key={recommendationAction}>
                    {recommendationAction}
                  </option>
                ))}
              </ValidatedField>
              <ValidatedField label="Ai Confidence" id="issue-aiConfidence" name="aiConfidence" data-cy="aiConfidence" type="text" />
              <ValidatedField label="Ai Reasoning" id="issue-aiReasoning" name="aiReasoning" data-cy="aiReasoning" type="textarea" />
              <ValidatedField
                label="Created At"
                id="issue-createdAt"
                name="createdAt"
                data-cy="createdAt"
                type="datetime-local"
                placeholder="YYYY-MM-DD HH:mm"
                validate={{
                  required: { value: true, message: 'Translation missing for entity.validation.required' },
                }}
              />
              <ValidatedField
                label="Updated At"
                id="issue-updatedAt"
                name="updatedAt"
                data-cy="updatedAt"
                type="datetime-local"
                placeholder="YYYY-MM-DD HH:mm"
              />
              <ValidatedField id="issue-decision" name="decision" data-cy="decision" label="Decision" type="select">
                <option value="" key="0" />
                {decisions
                  ? decisions.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.id}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <ValidatedField id="issue-customer" name="customer" data-cy="customer" label="Customer" type="select">
                <option value="" key="0" />
                {customers
                  ? customers.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.id}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <ValidatedField id="issue-transaction" name="transaction" data-cy="transaction" label="Transaction" type="select">
                <option value="" key="0" />
                {transactions
                  ? transactions.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.id}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <Button tag={Link} id="cancel-save" data-cy="entityCreateCancelButton" to="/issue" replace color="info">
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

export default IssueUpdate;
