package com.brevy.payments.service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * A DTO for the {@link com.brevy.payments.domain.Shipping} entity.
 */
@Schema(description = "Refactored Shipping Entity.")
@SuppressWarnings("common-java:DuplicatedBlocks")
public class ShippingDTO implements Serializable {

    private Long id;

    private String carrier;

    private String trackingNumber;

    private String status;

    private LocalDate estimatedDelivery;

    private Instant lastUpdate;

    private String lastLocation;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCarrier() {
        return carrier;
    }

    public void setCarrier(String carrier) {
        this.carrier = carrier;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public void setTrackingNumber(String trackingNumber) {
        this.trackingNumber = trackingNumber;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDate getEstimatedDelivery() {
        return estimatedDelivery;
    }

    public void setEstimatedDelivery(LocalDate estimatedDelivery) {
        this.estimatedDelivery = estimatedDelivery;
    }

    public Instant getLastUpdate() {
        return lastUpdate;
    }

    public void setLastUpdate(Instant lastUpdate) {
        this.lastUpdate = lastUpdate;
    }

    public String getLastLocation() {
        return lastLocation;
    }

    public void setLastLocation(String lastLocation) {
        this.lastLocation = lastLocation;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ShippingDTO)) {
            return false;
        }

        ShippingDTO shippingDTO = (ShippingDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, shippingDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "ShippingDTO{" +
            "id=" + getId() +
            ", carrier='" + getCarrier() + "'" +
            ", trackingNumber='" + getTrackingNumber() + "'" +
            ", status='" + getStatus() + "'" +
            ", estimatedDelivery='" + getEstimatedDelivery() + "'" +
            ", lastUpdate='" + getLastUpdate() + "'" +
            ", lastLocation='" + getLastLocation() + "'" +
            "}";
    }
}
