import React, { useEffect } from 'react';
import { TextFormat } from 'react-jhipster';
import { Link, useParams } from 'react-router-dom';
import { Button, Col, Row } from 'reactstrap';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT, APP_LOCAL_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './shipping.reducer';

export const ShippingDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id));
  }, []);

  const shippingEntity = useAppSelector(state => state.shipping.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="shippingDetailsHeading">Shipping</h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">Translation missing for global.field.id</span>
          </dt>
          <dd>{shippingEntity.id}</dd>
          <dt>
            <span id="carrier">Carrier</span>
          </dt>
          <dd>{shippingEntity.carrier}</dd>
          <dt>
            <span id="trackingNumber">Tracking Number</span>
          </dt>
          <dd>{shippingEntity.trackingNumber}</dd>
          <dt>
            <span id="status">Status</span>
          </dt>
          <dd>{shippingEntity.status}</dd>
          <dt>
            <span id="estimatedDelivery">Estimated Delivery</span>
          </dt>
          <dd>
            {shippingEntity.estimatedDelivery ? (
              <TextFormat value={shippingEntity.estimatedDelivery} type="date" format={APP_LOCAL_DATE_FORMAT} />
            ) : null}
          </dd>
          <dt>
            <span id="lastUpdate">Last Update</span>
          </dt>
          <dd>
            {shippingEntity.lastUpdate ? <TextFormat value={shippingEntity.lastUpdate} type="date" format={APP_DATE_FORMAT} /> : null}
          </dd>
          <dt>
            <span id="lastLocation">Last Location</span>
          </dt>
          <dd>{shippingEntity.lastLocation}</dd>
        </dl>
        <Button tag={Link} to="/shipping" replace color="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" /> <span className="d-none d-md-inline">Back</span>
        </Button>
        &nbsp;
        <Button tag={Link} to={`/shipping/${shippingEntity.id}/edit`} replace color="primary">
          <FontAwesomeIcon icon="pencil-alt" /> <span className="d-none d-md-inline">Edit</span>
        </Button>
      </Col>
    </Row>
  );
};

export default ShippingDetail;
