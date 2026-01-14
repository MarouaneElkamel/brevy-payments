import React, { useEffect } from 'react';
import { ValidatedField, ValidatedForm } from 'react-jhipster';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Button, Col, Row } from 'reactstrap';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';

import { createEntity, getEntity, reset, updateEntity } from './installment-plan.reducer';

export const InstallmentPlanUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const installmentPlanEntity = useAppSelector(state => state.installmentPlan.entity);
  const loading = useAppSelector(state => state.installmentPlan.loading);
  const updating = useAppSelector(state => state.installmentPlan.updating);
  const updateSuccess = useAppSelector(state => state.installmentPlan.updateSuccess);

  const handleClose = () => {
    navigate(`/installment-plan${location.search}`);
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
    if (values.totalInstallments !== undefined && typeof values.totalInstallments !== 'number') {
      values.totalInstallments = Number(values.totalInstallments);
    }
    if (values.amountPerInstallment !== undefined && typeof values.amountPerInstallment !== 'number') {
      values.amountPerInstallment = Number(values.amountPerInstallment);
    }
    if (values.installmentsPaid !== undefined && typeof values.installmentsPaid !== 'number') {
      values.installmentsPaid = Number(values.installmentsPaid);
    }

    const entity = {
      ...installmentPlanEntity,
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
          ...installmentPlanEntity,
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="brevyPaymentsApp.installmentPlan.home.createOrEditLabel" data-cy="InstallmentPlanCreateUpdateHeading">
            Create or edit a Installment Plan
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
                  id="installment-plan-id"
                  label="Translation missing for global.field.id"
                  validate={{ required: true }}
                />
              )}
              <ValidatedField
                label="Total Installments"
                id="installment-plan-totalInstallments"
                name="totalInstallments"
                data-cy="totalInstallments"
                type="text"
              />
              <ValidatedField
                label="Amount Per Installment"
                id="installment-plan-amountPerInstallment"
                name="amountPerInstallment"
                data-cy="amountPerInstallment"
                type="text"
              />
              <ValidatedField
                label="Installments Paid"
                id="installment-plan-installmentsPaid"
                name="installmentsPaid"
                data-cy="installmentsPaid"
                type="text"
              />
              <ValidatedField
                label="Next Due Date"
                id="installment-plan-nextDueDate"
                name="nextDueDate"
                data-cy="nextDueDate"
                type="date"
              />
              <Button tag={Link} id="cancel-save" data-cy="entityCreateCancelButton" to="/installment-plan" replace color="info">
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

export default InstallmentPlanUpdate;
