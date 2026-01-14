package com.brevy.payments.service.criteria;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;
import org.springdoc.core.annotations.ParameterObject;
import tech.jhipster.service.Criteria;
import tech.jhipster.service.filter.*;

/**
 * Criteria class for the {@link com.brevy.payments.domain.Shipping} entity. This class is used
 * in {@link com.brevy.payments.web.rest.ShippingResource} to receive all the possible filtering options from
 * the Http GET request parameters.
 * For example the following could be a valid request:
 * {@code /shippings?id.greaterThan=5&attr1.contains=something&attr2.specified=false}
 * As Spring is unable to properly convert the types, unless specific {@link Filter} class are used, we need to use
 * fix type specific filters.
 */
@ParameterObject
@SuppressWarnings("common-java:DuplicatedBlocks")
public class ShippingCriteria implements Serializable, Criteria {

    @Serial
    private static final long serialVersionUID = 1L;

    private LongFilter id;

    private StringFilter carrier;

    private StringFilter trackingNumber;

    private StringFilter status;

    private LocalDateFilter estimatedDelivery;

    private InstantFilter lastUpdate;

    private StringFilter lastLocation;

    private LongFilter transactionId;

    private Boolean distinct;

    public ShippingCriteria() {}

    public ShippingCriteria(ShippingCriteria other) {
        this.id = other.optionalId().map(LongFilter::copy).orElse(null);
        this.carrier = other.optionalCarrier().map(StringFilter::copy).orElse(null);
        this.trackingNumber = other.optionalTrackingNumber().map(StringFilter::copy).orElse(null);
        this.status = other.optionalStatus().map(StringFilter::copy).orElse(null);
        this.estimatedDelivery = other.optionalEstimatedDelivery().map(LocalDateFilter::copy).orElse(null);
        this.lastUpdate = other.optionalLastUpdate().map(InstantFilter::copy).orElse(null);
        this.lastLocation = other.optionalLastLocation().map(StringFilter::copy).orElse(null);
        this.transactionId = other.optionalTransactionId().map(LongFilter::copy).orElse(null);
        this.distinct = other.distinct;
    }

    @Override
    public ShippingCriteria copy() {
        return new ShippingCriteria(this);
    }

    public LongFilter getId() {
        return id;
    }

    public Optional<LongFilter> optionalId() {
        return Optional.ofNullable(id);
    }

    public LongFilter id() {
        if (id == null) {
            setId(new LongFilter());
        }
        return id;
    }

    public void setId(LongFilter id) {
        this.id = id;
    }

    public StringFilter getCarrier() {
        return carrier;
    }

    public Optional<StringFilter> optionalCarrier() {
        return Optional.ofNullable(carrier);
    }

    public StringFilter carrier() {
        if (carrier == null) {
            setCarrier(new StringFilter());
        }
        return carrier;
    }

    public void setCarrier(StringFilter carrier) {
        this.carrier = carrier;
    }

    public StringFilter getTrackingNumber() {
        return trackingNumber;
    }

    public Optional<StringFilter> optionalTrackingNumber() {
        return Optional.ofNullable(trackingNumber);
    }

    public StringFilter trackingNumber() {
        if (trackingNumber == null) {
            setTrackingNumber(new StringFilter());
        }
        return trackingNumber;
    }

    public void setTrackingNumber(StringFilter trackingNumber) {
        this.trackingNumber = trackingNumber;
    }

    public StringFilter getStatus() {
        return status;
    }

    public Optional<StringFilter> optionalStatus() {
        return Optional.ofNullable(status);
    }

    public StringFilter status() {
        if (status == null) {
            setStatus(new StringFilter());
        }
        return status;
    }

    public void setStatus(StringFilter status) {
        this.status = status;
    }

    public LocalDateFilter getEstimatedDelivery() {
        return estimatedDelivery;
    }

    public Optional<LocalDateFilter> optionalEstimatedDelivery() {
        return Optional.ofNullable(estimatedDelivery);
    }

    public LocalDateFilter estimatedDelivery() {
        if (estimatedDelivery == null) {
            setEstimatedDelivery(new LocalDateFilter());
        }
        return estimatedDelivery;
    }

    public void setEstimatedDelivery(LocalDateFilter estimatedDelivery) {
        this.estimatedDelivery = estimatedDelivery;
    }

    public InstantFilter getLastUpdate() {
        return lastUpdate;
    }

    public Optional<InstantFilter> optionalLastUpdate() {
        return Optional.ofNullable(lastUpdate);
    }

    public InstantFilter lastUpdate() {
        if (lastUpdate == null) {
            setLastUpdate(new InstantFilter());
        }
        return lastUpdate;
    }

    public void setLastUpdate(InstantFilter lastUpdate) {
        this.lastUpdate = lastUpdate;
    }

    public StringFilter getLastLocation() {
        return lastLocation;
    }

    public Optional<StringFilter> optionalLastLocation() {
        return Optional.ofNullable(lastLocation);
    }

    public StringFilter lastLocation() {
        if (lastLocation == null) {
            setLastLocation(new StringFilter());
        }
        return lastLocation;
    }

    public void setLastLocation(StringFilter lastLocation) {
        this.lastLocation = lastLocation;
    }

    public LongFilter getTransactionId() {
        return transactionId;
    }

    public Optional<LongFilter> optionalTransactionId() {
        return Optional.ofNullable(transactionId);
    }

    public LongFilter transactionId() {
        if (transactionId == null) {
            setTransactionId(new LongFilter());
        }
        return transactionId;
    }

    public void setTransactionId(LongFilter transactionId) {
        this.transactionId = transactionId;
    }

    public Boolean getDistinct() {
        return distinct;
    }

    public Optional<Boolean> optionalDistinct() {
        return Optional.ofNullable(distinct);
    }

    public Boolean distinct() {
        if (distinct == null) {
            setDistinct(true);
        }
        return distinct;
    }

    public void setDistinct(Boolean distinct) {
        this.distinct = distinct;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        final ShippingCriteria that = (ShippingCriteria) o;
        return (
            Objects.equals(id, that.id) &&
            Objects.equals(carrier, that.carrier) &&
            Objects.equals(trackingNumber, that.trackingNumber) &&
            Objects.equals(status, that.status) &&
            Objects.equals(estimatedDelivery, that.estimatedDelivery) &&
            Objects.equals(lastUpdate, that.lastUpdate) &&
            Objects.equals(lastLocation, that.lastLocation) &&
            Objects.equals(transactionId, that.transactionId) &&
            Objects.equals(distinct, that.distinct)
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, carrier, trackingNumber, status, estimatedDelivery, lastUpdate, lastLocation, transactionId, distinct);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "ShippingCriteria{" +
            optionalId().map(f -> "id=" + f + ", ").orElse("") +
            optionalCarrier().map(f -> "carrier=" + f + ", ").orElse("") +
            optionalTrackingNumber().map(f -> "trackingNumber=" + f + ", ").orElse("") +
            optionalStatus().map(f -> "status=" + f + ", ").orElse("") +
            optionalEstimatedDelivery().map(f -> "estimatedDelivery=" + f + ", ").orElse("") +
            optionalLastUpdate().map(f -> "lastUpdate=" + f + ", ").orElse("") +
            optionalLastLocation().map(f -> "lastLocation=" + f + ", ").orElse("") +
            optionalTransactionId().map(f -> "transactionId=" + f + ", ").orElse("") +
            optionalDistinct().map(f -> "distinct=" + f + ", ").orElse("") +
        "}";
    }
}
