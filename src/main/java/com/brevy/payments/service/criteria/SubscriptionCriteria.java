package com.brevy.payments.service.criteria;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;
import org.springdoc.core.annotations.ParameterObject;
import tech.jhipster.service.Criteria;
import tech.jhipster.service.filter.*;

/**
 * Criteria class for the {@link com.brevy.payments.domain.Subscription} entity. This class is used
 * in {@link com.brevy.payments.web.rest.SubscriptionResource} to receive all the possible filtering options from
 * the Http GET request parameters.
 * For example the following could be a valid request:
 * {@code /subscriptions?id.greaterThan=5&attr1.contains=something&attr2.specified=false}
 * As Spring is unable to properly convert the types, unless specific {@link Filter} class are used, we need to use
 * fix type specific filters.
 */
@ParameterObject
@SuppressWarnings("common-java:DuplicatedBlocks")
public class SubscriptionCriteria implements Serializable, Criteria {

    @Serial
    private static final long serialVersionUID = 1L;

    private LongFilter id;

    private StringFilter externalId;

    private IntegerFilter monthsActive;

    private BigDecimalFilter monthlyAmount;

    private LocalDateFilter nextBoxShipsDate;

    private StringFilter status;

    private LongFilter transactionId;

    private Boolean distinct;

    public SubscriptionCriteria() {}

    public SubscriptionCriteria(SubscriptionCriteria other) {
        this.id = other.optionalId().map(LongFilter::copy).orElse(null);
        this.externalId = other.optionalExternalId().map(StringFilter::copy).orElse(null);
        this.monthsActive = other.optionalMonthsActive().map(IntegerFilter::copy).orElse(null);
        this.monthlyAmount = other.optionalMonthlyAmount().map(BigDecimalFilter::copy).orElse(null);
        this.nextBoxShipsDate = other.optionalNextBoxShipsDate().map(LocalDateFilter::copy).orElse(null);
        this.status = other.optionalStatus().map(StringFilter::copy).orElse(null);
        this.transactionId = other.optionalTransactionId().map(LongFilter::copy).orElse(null);
        this.distinct = other.distinct;
    }

    @Override
    public SubscriptionCriteria copy() {
        return new SubscriptionCriteria(this);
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

    public StringFilter getExternalId() {
        return externalId;
    }

    public Optional<StringFilter> optionalExternalId() {
        return Optional.ofNullable(externalId);
    }

    public StringFilter externalId() {
        if (externalId == null) {
            setExternalId(new StringFilter());
        }
        return externalId;
    }

    public void setExternalId(StringFilter externalId) {
        this.externalId = externalId;
    }

    public IntegerFilter getMonthsActive() {
        return monthsActive;
    }

    public Optional<IntegerFilter> optionalMonthsActive() {
        return Optional.ofNullable(monthsActive);
    }

    public IntegerFilter monthsActive() {
        if (monthsActive == null) {
            setMonthsActive(new IntegerFilter());
        }
        return monthsActive;
    }

    public void setMonthsActive(IntegerFilter monthsActive) {
        this.monthsActive = monthsActive;
    }

    public BigDecimalFilter getMonthlyAmount() {
        return monthlyAmount;
    }

    public Optional<BigDecimalFilter> optionalMonthlyAmount() {
        return Optional.ofNullable(monthlyAmount);
    }

    public BigDecimalFilter monthlyAmount() {
        if (monthlyAmount == null) {
            setMonthlyAmount(new BigDecimalFilter());
        }
        return monthlyAmount;
    }

    public void setMonthlyAmount(BigDecimalFilter monthlyAmount) {
        this.monthlyAmount = monthlyAmount;
    }

    public LocalDateFilter getNextBoxShipsDate() {
        return nextBoxShipsDate;
    }

    public Optional<LocalDateFilter> optionalNextBoxShipsDate() {
        return Optional.ofNullable(nextBoxShipsDate);
    }

    public LocalDateFilter nextBoxShipsDate() {
        if (nextBoxShipsDate == null) {
            setNextBoxShipsDate(new LocalDateFilter());
        }
        return nextBoxShipsDate;
    }

    public void setNextBoxShipsDate(LocalDateFilter nextBoxShipsDate) {
        this.nextBoxShipsDate = nextBoxShipsDate;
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
        final SubscriptionCriteria that = (SubscriptionCriteria) o;
        return (
            Objects.equals(id, that.id) &&
            Objects.equals(externalId, that.externalId) &&
            Objects.equals(monthsActive, that.monthsActive) &&
            Objects.equals(monthlyAmount, that.monthlyAmount) &&
            Objects.equals(nextBoxShipsDate, that.nextBoxShipsDate) &&
            Objects.equals(status, that.status) &&
            Objects.equals(transactionId, that.transactionId) &&
            Objects.equals(distinct, that.distinct)
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, externalId, monthsActive, monthlyAmount, nextBoxShipsDate, status, transactionId, distinct);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "SubscriptionCriteria{" +
            optionalId().map(f -> "id=" + f + ", ").orElse("") +
            optionalExternalId().map(f -> "externalId=" + f + ", ").orElse("") +
            optionalMonthsActive().map(f -> "monthsActive=" + f + ", ").orElse("") +
            optionalMonthlyAmount().map(f -> "monthlyAmount=" + f + ", ").orElse("") +
            optionalNextBoxShipsDate().map(f -> "nextBoxShipsDate=" + f + ", ").orElse("") +
            optionalStatus().map(f -> "status=" + f + ", ").orElse("") +
            optionalTransactionId().map(f -> "transactionId=" + f + ", ").orElse("") +
            optionalDistinct().map(f -> "distinct=" + f + ", ").orElse("") +
        "}";
    }
}
