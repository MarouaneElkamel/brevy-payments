import React, { useEffect } from 'react';
import { ValidatedField, ValidatedForm } from 'react-jhipster';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Button, Col, Row } from 'reactstrap';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';

import { createEntity, getEntity, reset, updateEntity } from './subscription.reducer';

export const SubscriptionUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const subscriptionEntity = useAppSelector(state => state.subscription.entity);
  const loading = useAppSelector(state => state.subscription.loading);
  const updating = useAppSelector(state => state.subscription.updating);
  const updateSuccess = useAppSelector(state => state.subscription.updateSuccess);

  const handleClose = () => {
    navigate(`/subscription${location.search}`);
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
    if (values.monthsActive !== undefined && typeof values.monthsActive !== 'number') {
      values.monthsActive = Number(values.monthsActive);
    }
    if (values.monthlyAmount !== undefined && typeof values.monthlyAmount !== 'number') {
      values.monthlyAmount = Number(values.monthlyAmount);
    }

    const entity = {
      ...subscriptionEntity,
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
          ...subscriptionEntity,
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="brevyPaymentsApp.subscription.home.createOrEditLabel" data-cy="SubscriptionCreateUpdateHeading">
            Create or edit a Subscription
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
                  id="subscription-id"
                  label="Translation missing for global.field.id"
                  validate={{ required: true }}
                />
              )}
              <ValidatedField
                label="External Id"
                id="subscription-externalId"
                name="externalId"
                data-cy="externalId"
                type="text"
                validate={{}}
              />
              <ValidatedField label="Months Active" id="subscription-monthsActive" name="monthsActive" data-cy="monthsActive" type="text" />
              <ValidatedField
                label="Monthly Amount"
                id="subscription-monthlyAmount"
                name="monthlyAmount"
                data-cy="monthlyAmount"
                type="text"
              />
              <ValidatedField
                label="Next Box Ships Date"
                id="subscription-nextBoxShipsDate"
                name="nextBoxShipsDate"
                data-cy="nextBoxShipsDate"
                type="date"
              />
              <ValidatedField label="Status" id="subscription-status" name="status" data-cy="status" type="text" />
              <Button tag={Link} id="cancel-save" data-cy="entityCreateCancelButton" to="/subscription" replace color="info">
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

export default SubscriptionUpdate;
