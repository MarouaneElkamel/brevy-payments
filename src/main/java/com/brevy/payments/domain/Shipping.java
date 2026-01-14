package com.brevy.payments.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * Refactored Shipping Entity.
 */
@Entity
@Table(name = "shipping")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@SuppressWarnings("common-java:DuplicatedBlocks")
public class Shipping implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @Column(name = "carrier")
    private String carrier;

    @Column(name = "tracking_number")
    private String trackingNumber;

    @Column(name = "status")
    private String status;

    @Column(name = "estimated_delivery")
    private LocalDate estimatedDelivery;

    @Column(name = "last_update")
    private Instant lastUpdate;

    @Column(name = "last_location")
    private String lastLocation;

    @JsonIgnoreProperties(value = { "installmentPlan", "shipping", "subscription", "customer", "issues" }, allowSetters = true)
    @OneToOne(fetch = FetchType.LAZY, mappedBy = "shipping")
    private Transaction transaction;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Long getId() {
        return this.id;
    }

    public Shipping id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCarrier() {
        return this.carrier;
    }

    public Shipping carrier(String carrier) {
        this.setCarrier(carrier);
        return this;
    }

    public void setCarrier(String carrier) {
        this.carrier = carrier;
    }

    public String getTrackingNumber() {
        return this.trackingNumber;
    }

    public Shipping trackingNumber(String trackingNumber) {
        this.setTrackingNumber(trackingNumber);
        return this;
    }

    public void setTrackingNumber(String trackingNumber) {
        this.trackingNumber = trackingNumber;
    }

    public String getStatus() {
        return this.status;
    }

    public Shipping status(String status) {
        this.setStatus(status);
        return this;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDate getEstimatedDelivery() {
        return this.estimatedDelivery;
    }

    public Shipping estimatedDelivery(LocalDate estimatedDelivery) {
        this.setEstimatedDelivery(estimatedDelivery);
        return this;
    }

    public void setEstimatedDelivery(LocalDate estimatedDelivery) {
        this.estimatedDelivery = estimatedDelivery;
    }

    public Instant getLastUpdate() {
        return this.lastUpdate;
    }

    public Shipping lastUpdate(Instant lastUpdate) {
        this.setLastUpdate(lastUpdate);
        return this;
    }

    public void setLastUpdate(Instant lastUpdate) {
        this.lastUpdate = lastUpdate;
    }

    public String getLastLocation() {
        return this.lastLocation;
    }

    public Shipping lastLocation(String lastLocation) {
        this.setLastLocation(lastLocation);
        return this;
    }

    public void setLastLocation(String lastLocation) {
        this.lastLocation = lastLocation;
    }

    public Transaction getTransaction() {
        return this.transaction;
    }

    public void setTransaction(Transaction transaction) {
        if (this.transaction != null) {
            this.transaction.setShipping(null);
        }
        if (transaction != null) {
            transaction.setShipping(this);
        }
        this.transaction = transaction;
    }

    public Shipping transaction(Transaction transaction) {
        this.setTransaction(transaction);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Shipping)) {
            return false;
        }
        return getId() != null && getId().equals(((Shipping) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "Shipping{" +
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
