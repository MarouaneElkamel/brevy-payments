package com.brevy.payments.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * Refactored Subscription Entity.
 */
@Entity
@Table(name = "subscription")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@SuppressWarnings("common-java:DuplicatedBlocks")
public class Subscription implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @Column(name = "external_id", unique = true)
    private String externalId;

    @Column(name = "months_active")
    private Integer monthsActive;

    @Column(name = "monthly_amount", precision = 21, scale = 2)
    private BigDecimal monthlyAmount;

    @Column(name = "next_box_ships_date")
    private LocalDate nextBoxShipsDate;

    @Column(name = "status")
    private String status;

    @JsonIgnoreProperties(value = { "installmentPlan", "shipping", "subscription", "customer", "issues" }, allowSetters = true)
    @OneToOne(fetch = FetchType.LAZY, mappedBy = "subscription")
    private Transaction transaction;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Long getId() {
        return this.id;
    }

    public Subscription id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getExternalId() {
        return this.externalId;
    }

    public Subscription externalId(String externalId) {
        this.setExternalId(externalId);
        return this;
    }

    public void setExternalId(String externalId) {
        this.externalId = externalId;
    }

    public Integer getMonthsActive() {
        return this.monthsActive;
    }

    public Subscription monthsActive(Integer monthsActive) {
        this.setMonthsActive(monthsActive);
        return this;
    }

    public void setMonthsActive(Integer monthsActive) {
        this.monthsActive = monthsActive;
    }

    public BigDecimal getMonthlyAmount() {
        return this.monthlyAmount;
    }

    public Subscription monthlyAmount(BigDecimal monthlyAmount) {
        this.setMonthlyAmount(monthlyAmount);
        return this;
    }

    public void setMonthlyAmount(BigDecimal monthlyAmount) {
        this.monthlyAmount = monthlyAmount;
    }

    public LocalDate getNextBoxShipsDate() {
        return this.nextBoxShipsDate;
    }

    public Subscription nextBoxShipsDate(LocalDate nextBoxShipsDate) {
        this.setNextBoxShipsDate(nextBoxShipsDate);
        return this;
    }

    public void setNextBoxShipsDate(LocalDate nextBoxShipsDate) {
        this.nextBoxShipsDate = nextBoxShipsDate;
    }

    public String getStatus() {
        return this.status;
    }

    public Subscription status(String status) {
        this.setStatus(status);
        return this;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Transaction getTransaction() {
        return this.transaction;
    }

    public void setTransaction(Transaction transaction) {
        if (this.transaction != null) {
            this.transaction.setSubscription(null);
        }
        if (transaction != null) {
            transaction.setSubscription(this);
        }
        this.transaction = transaction;
    }

    public Subscription transaction(Transaction transaction) {
        this.setTransaction(transaction);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Subscription)) {
            return false;
        }
        return getId() != null && getId().equals(((Subscription) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "Subscription{" +
            "id=" + getId() +
            ", externalId='" + getExternalId() + "'" +
            ", monthsActive=" + getMonthsActive() +
            ", monthlyAmount=" + getMonthlyAmount() +
            ", nextBoxShipsDate='" + getNextBoxShipsDate() + "'" +
            ", status='" + getStatus() + "'" +
            "}";
    }
}
