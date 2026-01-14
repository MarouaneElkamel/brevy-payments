package com.brevy.payments.service.criteria;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;
import org.springdoc.core.annotations.ParameterObject;
import tech.jhipster.service.Criteria;
import tech.jhipster.service.filter.*;

/**
 * Criteria class for the {@link com.brevy.payments.domain.Transaction} entity. This class is used
 * in {@link com.brevy.payments.web.rest.TransactionResource} to receive all the possible filtering options from
 * the Http GET request parameters.
 * For example the following could be a valid request:
 * {@code /transactions?id.greaterThan=5&attr1.contains=something&attr2.specified=false}
 * As Spring is unable to properly convert the types, unless specific {@link Filter} class are used, we need to use
 * fix type specific filters.
 */
@ParameterObject
@SuppressWarnings("common-java:DuplicatedBlocks")
public class TransactionCriteria implements Serializable, Criteria {

    @Serial
    private static final long serialVersionUID = 1L;

    private LongFilter id;

    private StringFilter externalId;

    private StringFilter merchant;

    private BigDecimalFilter amount;

    private StringFilter paymentMethod;

    private StringFilter status;

    private StringFilter failureReason;

    private BooleanFilter isRecurring;

    private InstantFilter createdAt;

    private LongFilter installmentPlanId;

    private LongFilter shippingId;

    private LongFilter subscriptionId;

    private LongFilter customerId;

    private LongFilter issuesId;

    private Boolean distinct;

    public TransactionCriteria() {}

    public TransactionCriteria(TransactionCriteria other) {
        this.id = other.optionalId().map(LongFilter::copy).orElse(null);
        this.externalId = other.optionalExternalId().map(StringFilter::copy).orElse(null);
        this.merchant = other.optionalMerchant().map(StringFilter::copy).orElse(null);
        this.amount = other.optionalAmount().map(BigDecimalFilter::copy).orElse(null);
        this.paymentMethod = other.optionalPaymentMethod().map(StringFilter::copy).orElse(null);
        this.status = other.optionalStatus().map(StringFilter::copy).orElse(null);
        this.failureReason = other.optionalFailureReason().map(StringFilter::copy).orElse(null);
        this.isRecurring = other.optionalIsRecurring().map(BooleanFilter::copy).orElse(null);
        this.createdAt = other.optionalCreatedAt().map(InstantFilter::copy).orElse(null);
        this.installmentPlanId = other.optionalInstallmentPlanId().map(LongFilter::copy).orElse(null);
        this.shippingId = other.optionalShippingId().map(LongFilter::copy).orElse(null);
        this.subscriptionId = other.optionalSubscriptionId().map(LongFilter::copy).orElse(null);
        this.customerId = other.optionalCustomerId().map(LongFilter::copy).orElse(null);
        this.issuesId = other.optionalIssuesId().map(LongFilter::copy).orElse(null);
        this.distinct = other.distinct;
    }

    @Override
    public TransactionCriteria copy() {
        return new TransactionCriteria(this);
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

    public StringFilter getMerchant() {
        return merchant;
    }

    public Optional<StringFilter> optionalMerchant() {
        return Optional.ofNullable(merchant);
    }

    public StringFilter merchant() {
        if (merchant == null) {
            setMerchant(new StringFilter());
        }
        return merchant;
    }

    public void setMerchant(StringFilter merchant) {
        this.merchant = merchant;
    }

    public BigDecimalFilter getAmount() {
        return amount;
    }

    public Optional<BigDecimalFilter> optionalAmount() {
        return Optional.ofNullable(amount);
    }

    public BigDecimalFilter amount() {
        if (amount == null) {
            setAmount(new BigDecimalFilter());
        }
        return amount;
    }

    public void setAmount(BigDecimalFilter amount) {
        this.amount = amount;
    }

    public StringFilter getPaymentMethod() {
        return paymentMethod;
    }

    public Optional<StringFilter> optionalPaymentMethod() {
        return Optional.ofNullable(paymentMethod);
    }

    public StringFilter paymentMethod() {
        if (paymentMethod == null) {
            setPaymentMethod(new StringFilter());
        }
        return paymentMethod;
    }

    public void setPaymentMethod(StringFilter paymentMethod) {
        this.paymentMethod = paymentMethod;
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

    public StringFilter getFailureReason() {
        return failureReason;
    }

    public Optional<StringFilter> optionalFailureReason() {
        return Optional.ofNullable(failureReason);
    }

    public StringFilter failureReason() {
        if (failureReason == null) {
            setFailureReason(new StringFilter());
        }
        return failureReason;
    }

    public void setFailureReason(StringFilter failureReason) {
        this.failureReason = failureReason;
    }

    public BooleanFilter getIsRecurring() {
        return isRecurring;
    }

    public Optional<BooleanFilter> optionalIsRecurring() {
        return Optional.ofNullable(isRecurring);
    }

    public BooleanFilter isRecurring() {
        if (isRecurring == null) {
            setIsRecurring(new BooleanFilter());
        }
        return isRecurring;
    }

    public void setIsRecurring(BooleanFilter isRecurring) {
        this.isRecurring = isRecurring;
    }

    public InstantFilter getCreatedAt() {
        return createdAt;
    }

    public Optional<InstantFilter> optionalCreatedAt() {
        return Optional.ofNullable(createdAt);
    }

    public InstantFilter createdAt() {
        if (createdAt == null) {
            setCreatedAt(new InstantFilter());
        }
        return createdAt;
    }

    public void setCreatedAt(InstantFilter createdAt) {
        this.createdAt = createdAt;
    }

    public LongFilter getInstallmentPlanId() {
        return installmentPlanId;
    }

    public Optional<LongFilter> optionalInstallmentPlanId() {
        return Optional.ofNullable(installmentPlanId);
    }

    public LongFilter installmentPlanId() {
        if (installmentPlanId == null) {
            setInstallmentPlanId(new LongFilter());
        }
        return installmentPlanId;
    }

    public void setInstallmentPlanId(LongFilter installmentPlanId) {
        this.installmentPlanId = installmentPlanId;
    }

    public LongFilter getShippingId() {
        return shippingId;
    }

    public Optional<LongFilter> optionalShippingId() {
        return Optional.ofNullable(shippingId);
    }

    public LongFilter shippingId() {
        if (shippingId == null) {
            setShippingId(new LongFilter());
        }
        return shippingId;
    }

    public void setShippingId(LongFilter shippingId) {
        this.shippingId = shippingId;
    }

    public LongFilter getSubscriptionId() {
        return subscriptionId;
    }

    public Optional<LongFilter> optionalSubscriptionId() {
        return Optional.ofNullable(subscriptionId);
    }

    public LongFilter subscriptionId() {
        if (subscriptionId == null) {
            setSubscriptionId(new LongFilter());
        }
        return subscriptionId;
    }

    public void setSubscriptionId(LongFilter subscriptionId) {
        this.subscriptionId = subscriptionId;
    }

    public LongFilter getCustomerId() {
        return customerId;
    }

    public Optional<LongFilter> optionalCustomerId() {
        return Optional.ofNullable(customerId);
    }

    public LongFilter customerId() {
        if (customerId == null) {
            setCustomerId(new LongFilter());
        }
        return customerId;
    }

    public void setCustomerId(LongFilter customerId) {
        this.customerId = customerId;
    }

    public LongFilter getIssuesId() {
        return issuesId;
    }

    public Optional<LongFilter> optionalIssuesId() {
        return Optional.ofNullable(issuesId);
    }

    public LongFilter issuesId() {
        if (issuesId == null) {
            setIssuesId(new LongFilter());
        }
        return issuesId;
    }

    public void setIssuesId(LongFilter issuesId) {
        this.issuesId = issuesId;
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
        final TransactionCriteria that = (TransactionCriteria) o;
        return (
            Objects.equals(id, that.id) &&
            Objects.equals(externalId, that.externalId) &&
            Objects.equals(merchant, that.merchant) &&
            Objects.equals(amount, that.amount) &&
            Objects.equals(paymentMethod, that.paymentMethod) &&
            Objects.equals(status, that.status) &&
            Objects.equals(failureReason, that.failureReason) &&
            Objects.equals(isRecurring, that.isRecurring) &&
            Objects.equals(createdAt, that.createdAt) &&
            Objects.equals(installmentPlanId, that.installmentPlanId) &&
            Objects.equals(shippingId, that.shippingId) &&
            Objects.equals(subscriptionId, that.subscriptionId) &&
            Objects.equals(customerId, that.customerId) &&
            Objects.equals(issuesId, that.issuesId) &&
            Objects.equals(distinct, that.distinct)
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(
            id,
            externalId,
            merchant,
            amount,
            paymentMethod,
            status,
            failureReason,
            isRecurring,
            createdAt,
            installmentPlanId,
            shippingId,
            subscriptionId,
            customerId,
            issuesId,
            distinct
        );
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "TransactionCriteria{" +
            optionalId().map(f -> "id=" + f + ", ").orElse("") +
            optionalExternalId().map(f -> "externalId=" + f + ", ").orElse("") +
            optionalMerchant().map(f -> "merchant=" + f + ", ").orElse("") +
            optionalAmount().map(f -> "amount=" + f + ", ").orElse("") +
            optionalPaymentMethod().map(f -> "paymentMethod=" + f + ", ").orElse("") +
            optionalStatus().map(f -> "status=" + f + ", ").orElse("") +
            optionalFailureReason().map(f -> "failureReason=" + f + ", ").orElse("") +
            optionalIsRecurring().map(f -> "isRecurring=" + f + ", ").orElse("") +
            optionalCreatedAt().map(f -> "createdAt=" + f + ", ").orElse("") +
            optionalInstallmentPlanId().map(f -> "installmentPlanId=" + f + ", ").orElse("") +
            optionalShippingId().map(f -> "shippingId=" + f + ", ").orElse("") +
            optionalSubscriptionId().map(f -> "subscriptionId=" + f + ", ").orElse("") +
            optionalCustomerId().map(f -> "customerId=" + f + ", ").orElse("") +
            optionalIssuesId().map(f -> "issuesId=" + f + ", ").orElse("") +
            optionalDistinct().map(f -> "distinct=" + f + ", ").orElse("") +
        "}";
    }
}
