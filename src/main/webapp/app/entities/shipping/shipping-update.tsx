import React, { useEffect } from 'react';
import { ValidatedField, ValidatedForm } from 'react-jhipster';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Button, Col, Row } from 'reactstrap';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { convertDateTimeFromServer, convertDateTimeToServer, displayDefaultDateTime } from 'app/shared/util/date-utils';

import { createEntity, getEntity, reset, updateEntity } from './shipping.reducer';

export const ShippingUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const shippingEntity = useAppSelector(state => state.shipping.entity);
  const loading = useAppSelector(state => state.shipping.loading);
  const updating = useAppSelector(state => state.shipping.updating);
  const updateSuccess = useAppSelector(state => state.shipping.updateSuccess);

  const handleClose = () => {
    navigate(`/shipping${location.search}`);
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
    values.lastUpdate = convertDateTimeToServer(values.lastUpdate);

    const entity = {
      ...shippingEntity,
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
      ? {
          lastUpdate: displayDefaultDateTime(),
        }
      : {
          ...shippingEntity,
          lastUpdate: convertDateTimeFromServer(shippingEntity.lastUpdate),
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="brevyPaymentsApp.shipping.home.createOrEditLabel" data-cy="ShippingCreateUpdateHeading">
            Create or edit a Shipping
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
                  id="shipping-id"
                  label="Translation missing for global.field.id"
                  validate={{ required: true }}
                />
              )}
              <ValidatedField label="Carrier" id="shipping-carrier" name="carrier" data-cy="carrier" type="text" />
              <ValidatedField
                label="Tracking Number"
                id="shipping-trackingNumber"
                name="trackingNumber"
                data-cy="trackingNumber"
                type="text"
              />
              <ValidatedField label="Status" id="shipping-status" name="status" data-cy="status" type="text" />
              <ValidatedField
                label="Estimated Delivery"
                id="shipping-estimatedDelivery"
                name="estimatedDelivery"
                data-cy="estimatedDelivery"
                type="date"
              />
              <ValidatedField
                label="Last Update"
                id="shipping-lastUpdate"
                name="lastUpdate"
                data-cy="lastUpdate"
                type="datetime-local"
                placeholder="YYYY-MM-DD HH:mm"
              />
              <ValidatedField label="Last Location" id="shipping-lastLocation" name="lastLocation" data-cy="lastLocation" type="text" />
              <Button tag={Link} id="cancel-save" data-cy="entityCreateCancelButton" to="/shipping" replace color="info">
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

export default ShippingUpdate;
