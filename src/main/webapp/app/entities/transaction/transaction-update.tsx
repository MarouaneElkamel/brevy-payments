import React, { useEffect } from 'react';
import { ValidatedField, ValidatedForm } from 'react-jhipster';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Button, Col, Row } from 'reactstrap';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { getEntities as getCustomers } from 'app/entities/customer/customer.reducer';
import { getEntities as getInstallmentPlans } from 'app/entities/installment-plan/installment-plan.reducer';
import { getEntities as getShippings } from 'app/entities/shipping/shipping.reducer';
import { getEntities as getSubscriptions } from 'app/entities/subscription/subscription.reducer';
import { convertDateTimeFromServer, convertDateTimeToServer, displayDefaultDateTime } from 'app/shared/util/date-utils';

import { createEntity, getEntity, reset, updateEntity } from './transaction.reducer';

export const TransactionUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const installmentPlans = useAppSelector(state => state.installmentPlan.entities);
  const shippings = useAppSelector(state => state.shipping.entities);
  const subscriptions = useAppSelector(state => state.subscription.entities);
  const customers = useAppSelector(state => state.customer.entities);
  const transactionEntity = useAppSelector(state => state.transaction.entity);
  const loading = useAppSelector(state => state.transaction.loading);
  const updating = useAppSelector(state => state.transaction.updating);
  const updateSuccess = useAppSelector(state => state.transaction.updateSuccess);

  const handleClose = () => {
    navigate(`/transaction${location.search}`);
  };

  useEffect(() => {
    if (isNew) {
      dispatch(reset());
    } else {
      dispatch(getEntity(id));
    }

    dispatch(getInstallmentPlans({}));
    dispatch(getShippings({}));
    dispatch(getSubscriptions({}));
    dispatch(getCustomers({}));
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
    values.createdAt = convertDateTimeToServer(values.createdAt);

    const entity = {
      ...transactionEntity,
      ...values,
      installmentPlan: installmentPlans.find(it => it.id.toString() === values.installmentPlan?.toString()),
      shipping: shippings.find(it => it.id.toString() === values.shipping?.toString()),
      subscription: subscriptions.find(it => it.id.toString() === values.subscription?.toString()),
      customer: customers.find(it => it.id.toString() === values.customer?.toString()),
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
        }
      : {
          ...transactionEntity,
          createdAt: convertDateTimeFromServer(transactionEntity.createdAt),
          installmentPlan: transactionEntity?.installmentPlan?.id,
          shipping: transactionEntity?.shipping?.id,
          subscription: transactionEntity?.subscription?.id,
          customer: transactionEntity?.customer?.id,
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="brevyPaymentsApp.transaction.home.createOrEditLabel" data-cy="TransactionCreateUpdateHeading">
            Create or edit a Transaction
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
                  id="transaction-id"
                  label="Translation missing for global.field.id"
                  validate={{ required: true }}
                />
              )}
              <ValidatedField
                label="External Id"
                id="transaction-externalId"
                name="externalId"
                data-cy="externalId"
                type="text"
                validate={{
                  required: { value: true, message: 'Translation missing for entity.validation.required' },
                }}
              />
              <ValidatedField label="Merchant" id="transaction-merchant" name="merchant" data-cy="merchant" type="text" />
              <ValidatedField label="Amount" id="transaction-amount" name="amount" data-cy="amount" type="text" />
              <ValidatedField
                label="Payment Method"
                id="transaction-paymentMethod"
                name="paymentMethod"
                data-cy="paymentMethod"
                type="text"
              />
              <ValidatedField label="Status" id="transaction-status" name="status" data-cy="status" type="text" />
              <ValidatedField
                label="Failure Reason"
                id="transaction-failureReason"
                name="failureReason"
                data-cy="failureReason"
                type="text"
              />
              <ValidatedField
                label="Is Recurring"
                id="transaction-isRecurring"
                name="isRecurring"
                data-cy="isRecurring"
                check
                type="checkbox"
              />
              <ValidatedField
                label="Created At"
                id="transaction-createdAt"
                name="createdAt"
                data-cy="createdAt"
                type="datetime-local"
                placeholder="YYYY-MM-DD HH:mm"
              />
              <ValidatedField
                id="transaction-installmentPlan"
                name="installmentPlan"
                data-cy="installmentPlan"
                label="Installment Plan"
                type="select"
              >
                <option value="" key="0" />
                {installmentPlans
                  ? installmentPlans.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.id}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <ValidatedField id="transaction-shipping" name="shipping" data-cy="shipping" label="Shipping" type="select">
                <option value="" key="0" />
                {shippings
                  ? shippings.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.id}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <ValidatedField id="transaction-subscription" name="subscription" data-cy="subscription" label="Subscription" type="select">
                <option value="" key="0" />
                {subscriptions
                  ? subscriptions.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.id}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <ValidatedField id="transaction-customer" name="customer" data-cy="customer" label="Customer" type="select">
                <option value="" key="0" />
                {customers
                  ? customers.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.id}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <Button tag={Link} id="cancel-save" data-cy="entityCreateCancelButton" to="/transaction" replace color="info">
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

export default TransactionUpdate;
