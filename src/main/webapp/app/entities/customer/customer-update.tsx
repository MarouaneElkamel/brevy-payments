import React, { useEffect } from 'react';
import { ValidatedField, ValidatedForm } from 'react-jhipster';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Button, Col, Row } from 'reactstrap';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { RiskScore } from 'app/shared/model/enumerations/risk-score.model';

import { createEntity, getEntity, reset, updateEntity } from './customer.reducer';

export const CustomerUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const customerEntity = useAppSelector(state => state.customer.entity);
  const loading = useAppSelector(state => state.customer.loading);
  const updating = useAppSelector(state => state.customer.updating);
  const updateSuccess = useAppSelector(state => state.customer.updateSuccess);
  const riskScoreValues = Object.keys(RiskScore);

  const handleClose = () => {
    navigate(`/customer${location.search}`);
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
    if (values.lifetimeTransactions !== undefined && typeof values.lifetimeTransactions !== 'number') {
      values.lifetimeTransactions = Number(values.lifetimeTransactions);
    }
    if (values.lifetimeSpend !== undefined && typeof values.lifetimeSpend !== 'number') {
      values.lifetimeSpend = Number(values.lifetimeSpend);
    }
    if (values.successfulPayments !== undefined && typeof values.successfulPayments !== 'number') {
      values.successfulPayments = Number(values.successfulPayments);
    }
    if (values.failedPayments !== undefined && typeof values.failedPayments !== 'number') {
      values.failedPayments = Number(values.failedPayments);
    }
    if (values.disputesFiled !== undefined && typeof values.disputesFiled !== 'number') {
      values.disputesFiled = Number(values.disputesFiled);
    }
    if (values.disputesWon !== undefined && typeof values.disputesWon !== 'number') {
      values.disputesWon = Number(values.disputesWon);
    }
    if (values.currentInstallmentPlans !== undefined && typeof values.currentInstallmentPlans !== 'number') {
      values.currentInstallmentPlans = Number(values.currentInstallmentPlans);
    }

    const entity = {
      ...customerEntity,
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
      ? {}
      : {
          riskScore: 'LOW',
          ...customerEntity,
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="brevyPaymentsApp.customer.home.createOrEditLabel" data-cy="CustomerCreateUpdateHeading">
            Create or edit a Customer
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
                  id="customer-id"
                  label="Translation missing for global.field.id"
                  validate={{ required: true }}
                />
              )}
              <ValidatedField
                label="External Id"
                id="customer-externalId"
                name="externalId"
                data-cy="externalId"
                type="text"
                validate={{
                  required: { value: true, message: 'Translation missing for entity.validation.required' },
                }}
              />
              <ValidatedField
                label="Email"
                id="customer-email"
                name="email"
                data-cy="email"
                type="text"
                validate={{
                  required: { value: true, message: 'Translation missing for entity.validation.required' },
                }}
              />
              <ValidatedField label="Name" id="customer-name" name="name" data-cy="name" type="text" />
              <ValidatedField
                label="Account Created"
                id="customer-accountCreated"
                name="accountCreated"
                data-cy="accountCreated"
                type="date"
              />
              <ValidatedField
                label="Lifetime Transactions"
                id="customer-lifetimeTransactions"
                name="lifetimeTransactions"
                data-cy="lifetimeTransactions"
                type="text"
              />
              <ValidatedField label="Lifetime Spend" id="customer-lifetimeSpend" name="lifetimeSpend" data-cy="lifetimeSpend" type="text" />
              <ValidatedField
                label="Successful Payments"
                id="customer-successfulPayments"
                name="successfulPayments"
                data-cy="successfulPayments"
                type="text"
              />
              <ValidatedField
                label="Failed Payments"
                id="customer-failedPayments"
                name="failedPayments"
                data-cy="failedPayments"
                type="text"
              />
              <ValidatedField label="Disputes Filed" id="customer-disputesFiled" name="disputesFiled" data-cy="disputesFiled" type="text" />
              <ValidatedField label="Disputes Won" id="customer-disputesWon" name="disputesWon" data-cy="disputesWon" type="text" />
              <ValidatedField
                label="Current Installment Plans"
                id="customer-currentInstallmentPlans"
                name="currentInstallmentPlans"
                data-cy="currentInstallmentPlans"
                type="text"
              />
              <ValidatedField label="Risk Score" id="customer-riskScore" name="riskScore" data-cy="riskScore" type="select">
                {riskScoreValues.map(riskScore => (
                  <option value={riskScore} key={riskScore}>
                    {riskScore}
                  </option>
                ))}
              </ValidatedField>
              <ValidatedField label="Notes" id="customer-notes" name="notes" data-cy="notes" type="textarea" />
              <Button tag={Link} id="cancel-save" data-cy="entityCreateCancelButton" to="/customer" replace color="info">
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

export default CustomerUpdate;
