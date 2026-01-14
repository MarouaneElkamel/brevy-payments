package com.brevy.payments.service.criteria;

import com.brevy.payments.domain.enumeration.IssueStatus;
import com.brevy.payments.domain.enumeration.IssueType;
import com.brevy.payments.domain.enumeration.Priority;
import com.brevy.payments.domain.enumeration.RecommendationAction;
import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;
import org.springdoc.core.annotations.ParameterObject;
import tech.jhipster.service.Criteria;
import tech.jhipster.service.filter.*;

/**
 * Criteria class for the {@link com.brevy.payments.domain.Issue} entity. This class is used
 * in {@link com.brevy.payments.web.rest.IssueResource} to receive all the possible filtering options from
 * the Http GET request parameters.
 * For example the following could be a valid request:
 * {@code /issues?id.greaterThan=5&attr1.contains=something&attr2.specified=false}
 * As Spring is unable to properly convert the types, unless specific {@link Filter} class are used, we need to use
 * fix type specific filters.
 */
@ParameterObject
@SuppressWarnings("common-java:DuplicatedBlocks")
public class IssueCriteria implements Serializable, Criteria {

    /**
     * Class for filtering IssueType
     */
    public static class IssueTypeFilter extends Filter<IssueType> {

        public IssueTypeFilter() {}

        public IssueTypeFilter(IssueTypeFilter filter) {
            super(filter);
        }

        @Override
        public IssueTypeFilter copy() {
            return new IssueTypeFilter(this);
        }
    }

    /**
     * Class for filtering IssueStatus
     */
    public static class IssueStatusFilter extends Filter<IssueStatus> {

        public IssueStatusFilter() {}

        public IssueStatusFilter(IssueStatusFilter filter) {
            super(filter);
        }

        @Override
        public IssueStatusFilter copy() {
            return new IssueStatusFilter(this);
        }
    }

    /**
     * Class for filtering Priority
     */
    public static class PriorityFilter extends Filter<Priority> {

        public PriorityFilter() {}

        public PriorityFilter(PriorityFilter filter) {
            super(filter);
        }

        @Override
        public PriorityFilter copy() {
            return new PriorityFilter(this);
        }
    }

    /**
     * Class for filtering RecommendationAction
     */
    public static class RecommendationActionFilter extends Filter<RecommendationAction> {

        public RecommendationActionFilter() {}

        public RecommendationActionFilter(RecommendationActionFilter filter) {
            super(filter);
        }

        @Override
        public RecommendationActionFilter copy() {
            return new RecommendationActionFilter(this);
        }
    }

    @Serial
    private static final long serialVersionUID = 1L;

    private LongFilter id;

    private StringFilter externalId;

    private IssueTypeFilter type;

    private IssueStatusFilter status;

    private PriorityFilter priority;

    private BigDecimalFilter amount;

    private StringFilter merchant;

    private StringFilter errorCode;

    private IntegerFilter autoRetryCount;

    private BooleanFilter isRecurring;

    private IntegerFilter installmentNumber;

    private IntegerFilter installmentsTotal;

    private BigDecimalFilter amountDue;

    private IntegerFilter daysOverdue;

    private StringFilter reason;

    private IntegerFilter daysSincePurchase;

    private BooleanFilter isInstallmentPlan;

    private IntegerFilter installmentsPaid;

    private RecommendationActionFilter aiRecommendation;

    private DoubleFilter aiConfidence;

    private InstantFilter createdAt;

    private InstantFilter updatedAt;

    private LongFilter decisionId;

    private LongFilter statusHistoryId;

    private LongFilter customerId;

    private LongFilter transactionId;

    private Boolean distinct;

    public IssueCriteria() {}

    public IssueCriteria(IssueCriteria other) {
        this.id = other.optionalId().map(LongFilter::copy).orElse(null);
        this.externalId = other.optionalExternalId().map(StringFilter::copy).orElse(null);
        this.type = other.optionalType().map(IssueTypeFilter::copy).orElse(null);
        this.status = other.optionalStatus().map(IssueStatusFilter::copy).orElse(null);
        this.priority = other.optionalPriority().map(PriorityFilter::copy).orElse(null);
        this.amount = other.optionalAmount().map(BigDecimalFilter::copy).orElse(null);
        this.merchant = other.optionalMerchant().map(StringFilter::copy).orElse(null);
        this.errorCode = other.optionalErrorCode().map(StringFilter::copy).orElse(null);
        this.autoRetryCount = other.optionalAutoRetryCount().map(IntegerFilter::copy).orElse(null);
        this.isRecurring = other.optionalIsRecurring().map(BooleanFilter::copy).orElse(null);
        this.installmentNumber = other.optionalInstallmentNumber().map(IntegerFilter::copy).orElse(null);
        this.installmentsTotal = other.optionalInstallmentsTotal().map(IntegerFilter::copy).orElse(null);
        this.amountDue = other.optionalAmountDue().map(BigDecimalFilter::copy).orElse(null);
        this.daysOverdue = other.optionalDaysOverdue().map(IntegerFilter::copy).orElse(null);
        this.reason = other.optionalReason().map(StringFilter::copy).orElse(null);
        this.daysSincePurchase = other.optionalDaysSincePurchase().map(IntegerFilter::copy).orElse(null);
        this.isInstallmentPlan = other.optionalIsInstallmentPlan().map(BooleanFilter::copy).orElse(null);
        this.installmentsPaid = other.optionalInstallmentsPaid().map(IntegerFilter::copy).orElse(null);
        this.aiRecommendation = other.optionalAiRecommendation().map(RecommendationActionFilter::copy).orElse(null);
        this.aiConfidence = other.optionalAiConfidence().map(DoubleFilter::copy).orElse(null);
        this.createdAt = other.optionalCreatedAt().map(InstantFilter::copy).orElse(null);
        this.updatedAt = other.optionalUpdatedAt().map(InstantFilter::copy).orElse(null);
        this.decisionId = other.optionalDecisionId().map(LongFilter::copy).orElse(null);
        this.statusHistoryId = other.optionalStatusHistoryId().map(LongFilter::copy).orElse(null);
        this.customerId = other.optionalCustomerId().map(LongFilter::copy).orElse(null);
        this.transactionId = other.optionalTransactionId().map(LongFilter::copy).orElse(null);
        this.distinct = other.distinct;
    }

    @Override
    public IssueCriteria copy() {
        return new IssueCriteria(this);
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

    public IssueTypeFilter getType() {
        return type;
    }

    public Optional<IssueTypeFilter> optionalType() {
        return Optional.ofNullable(type);
    }

    public IssueTypeFilter type() {
        if (type == null) {
            setType(new IssueTypeFilter());
        }
        return type;
    }

    public void setType(IssueTypeFilter type) {
        this.type = type;
    }

    public IssueStatusFilter getStatus() {
        return status;
    }

    public Optional<IssueStatusFilter> optionalStatus() {
        return Optional.ofNullable(status);
    }

    public IssueStatusFilter status() {
        if (status == null) {
            setStatus(new IssueStatusFilter());
        }
        return status;
    }

    public void setStatus(IssueStatusFilter status) {
        this.status = status;
    }

    public PriorityFilter getPriority() {
        return priority;
    }

    public Optional<PriorityFilter> optionalPriority() {
        return Optional.ofNullable(priority);
    }

    public PriorityFilter priority() {
        if (priority == null) {
            setPriority(new PriorityFilter());
        }
        return priority;
    }

    public void setPriority(PriorityFilter priority) {
        this.priority = priority;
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

    public StringFilter getErrorCode() {
        return errorCode;
    }

    public Optional<StringFilter> optionalErrorCode() {
        return Optional.ofNullable(errorCode);
    }

    public StringFilter errorCode() {
        if (errorCode == null) {
            setErrorCode(new StringFilter());
        }
        return errorCode;
    }

    public void setErrorCode(StringFilter errorCode) {
        this.errorCode = errorCode;
    }

    public IntegerFilter getAutoRetryCount() {
        return autoRetryCount;
    }

    public Optional<IntegerFilter> optionalAutoRetryCount() {
        return Optional.ofNullable(autoRetryCount);
    }

    public IntegerFilter autoRetryCount() {
        if (autoRetryCount == null) {
            setAutoRetryCount(new IntegerFilter());
        }
        return autoRetryCount;
    }

    public void setAutoRetryCount(IntegerFilter autoRetryCount) {
        this.autoRetryCount = autoRetryCount;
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

    public IntegerFilter getInstallmentNumber() {
        return installmentNumber;
    }

    public Optional<IntegerFilter> optionalInstallmentNumber() {
        return Optional.ofNullable(installmentNumber);
    }

    public IntegerFilter installmentNumber() {
        if (installmentNumber == null) {
            setInstallmentNumber(new IntegerFilter());
        }
        return installmentNumber;
    }

    public void setInstallmentNumber(IntegerFilter installmentNumber) {
        this.installmentNumber = installmentNumber;
    }

    public IntegerFilter getInstallmentsTotal() {
        return installmentsTotal;
    }

    public Optional<IntegerFilter> optionalInstallmentsTotal() {
        return Optional.ofNullable(installmentsTotal);
    }

    public IntegerFilter installmentsTotal() {
        if (installmentsTotal == null) {
            setInstallmentsTotal(new IntegerFilter());
        }
        return installmentsTotal;
    }

    public void setInstallmentsTotal(IntegerFilter installmentsTotal) {
        this.installmentsTotal = installmentsTotal;
    }

    public BigDecimalFilter getAmountDue() {
        return amountDue;
    }

    public Optional<BigDecimalFilter> optionalAmountDue() {
        return Optional.ofNullable(amountDue);
    }

    public BigDecimalFilter amountDue() {
        if (amountDue == null) {
            setAmountDue(new BigDecimalFilter());
        }
        return amountDue;
    }

    public void setAmountDue(BigDecimalFilter amountDue) {
        this.amountDue = amountDue;
    }

    public IntegerFilter getDaysOverdue() {
        return daysOverdue;
    }

    public Optional<IntegerFilter> optionalDaysOverdue() {
        return Optional.ofNullable(daysOverdue);
    }

    public IntegerFilter daysOverdue() {
        if (daysOverdue == null) {
            setDaysOverdue(new IntegerFilter());
        }
        return daysOverdue;
    }

    public void setDaysOverdue(IntegerFilter daysOverdue) {
        this.daysOverdue = daysOverdue;
    }

    public StringFilter getReason() {
        return reason;
    }

    public Optional<StringFilter> optionalReason() {
        return Optional.ofNullable(reason);
    }

    public StringFilter reason() {
        if (reason == null) {
            setReason(new StringFilter());
        }
        return reason;
    }

    public void setReason(StringFilter reason) {
        this.reason = reason;
    }

    public IntegerFilter getDaysSincePurchase() {
        return daysSincePurchase;
    }

    public Optional<IntegerFilter> optionalDaysSincePurchase() {
        return Optional.ofNullable(daysSincePurchase);
    }

    public IntegerFilter daysSincePurchase() {
        if (daysSincePurchase == null) {
            setDaysSincePurchase(new IntegerFilter());
        }
        return daysSincePurchase;
    }

    public void setDaysSincePurchase(IntegerFilter daysSincePurchase) {
        this.daysSincePurchase = daysSincePurchase;
    }

    public BooleanFilter getIsInstallmentPlan() {
        return isInstallmentPlan;
    }

    public Optional<BooleanFilter> optionalIsInstallmentPlan() {
        return Optional.ofNullable(isInstallmentPlan);
    }

    public BooleanFilter isInstallmentPlan() {
        if (isInstallmentPlan == null) {
            setIsInstallmentPlan(new BooleanFilter());
        }
        return isInstallmentPlan;
    }

    public void setIsInstallmentPlan(BooleanFilter isInstallmentPlan) {
        this.isInstallmentPlan = isInstallmentPlan;
    }

    public IntegerFilter getInstallmentsPaid() {
        return installmentsPaid;
    }

    public Optional<IntegerFilter> optionalInstallmentsPaid() {
        return Optional.ofNullable(installmentsPaid);
    }

    public IntegerFilter installmentsPaid() {
        if (installmentsPaid == null) {
            setInstallmentsPaid(new IntegerFilter());
        }
        return installmentsPaid;
    }

    public void setInstallmentsPaid(IntegerFilter installmentsPaid) {
        this.installmentsPaid = installmentsPaid;
    }

    public RecommendationActionFilter getAiRecommendation() {
        return aiRecommendation;
    }

    public Optional<RecommendationActionFilter> optionalAiRecommendation() {
        return Optional.ofNullable(aiRecommendation);
    }

    public RecommendationActionFilter aiRecommendation() {
        if (aiRecommendation == null) {
            setAiRecommendation(new RecommendationActionFilter());
        }
        return aiRecommendation;
    }

    public void setAiRecommendation(RecommendationActionFilter aiRecommendation) {
        this.aiRecommendation = aiRecommendation;
    }

    public DoubleFilter getAiConfidence() {
        return aiConfidence;
    }

    public Optional<DoubleFilter> optionalAiConfidence() {
        return Optional.ofNullable(aiConfidence);
    }

    public DoubleFilter aiConfidence() {
        if (aiConfidence == null) {
            setAiConfidence(new DoubleFilter());
        }
        return aiConfidence;
    }

    public void setAiConfidence(DoubleFilter aiConfidence) {
        this.aiConfidence = aiConfidence;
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

    public InstantFilter getUpdatedAt() {
        return updatedAt;
    }

    public Optional<InstantFilter> optionalUpdatedAt() {
        return Optional.ofNullable(updatedAt);
    }

    public InstantFilter updatedAt() {
        if (updatedAt == null) {
            setUpdatedAt(new InstantFilter());
        }
        return updatedAt;
    }

    public void setUpdatedAt(InstantFilter updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LongFilter getDecisionId() {
        return decisionId;
    }

    public Optional<LongFilter> optionalDecisionId() {
        return Optional.ofNullable(decisionId);
    }

    public LongFilter decisionId() {
        if (decisionId == null) {
            setDecisionId(new LongFilter());
        }
        return decisionId;
    }

    public void setDecisionId(LongFilter decisionId) {
        this.decisionId = decisionId;
    }

    public LongFilter getStatusHistoryId() {
        return statusHistoryId;
    }

    public Optional<LongFilter> optionalStatusHistoryId() {
        return Optional.ofNullable(statusHistoryId);
    }

    public LongFilter statusHistoryId() {
        if (statusHistoryId == null) {
            setStatusHistoryId(new LongFilter());
        }
        return statusHistoryId;
    }

    public void setStatusHistoryId(LongFilter statusHistoryId) {
        this.statusHistoryId = statusHistoryId;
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
        final IssueCriteria that = (IssueCriteria) o;
        return (
            Objects.equals(id, that.id) &&
            Objects.equals(externalId, that.externalId) &&
            Objects.equals(type, that.type) &&
            Objects.equals(status, that.status) &&
            Objects.equals(priority, that.priority) &&
            Objects.equals(amount, that.amount) &&
            Objects.equals(merchant, that.merchant) &&
            Objects.equals(errorCode, that.errorCode) &&
            Objects.equals(autoRetryCount, that.autoRetryCount) &&
            Objects.equals(isRecurring, that.isRecurring) &&
            Objects.equals(installmentNumber, that.installmentNumber) &&
            Objects.equals(installmentsTotal, that.installmentsTotal) &&
            Objects.equals(amountDue, that.amountDue) &&
            Objects.equals(daysOverdue, that.daysOverdue) &&
            Objects.equals(reason, that.reason) &&
            Objects.equals(daysSincePurchase, that.daysSincePurchase) &&
            Objects.equals(isInstallmentPlan, that.isInstallmentPlan) &&
            Objects.equals(installmentsPaid, that.installmentsPaid) &&
            Objects.equals(aiRecommendation, that.aiRecommendation) &&
            Objects.equals(aiConfidence, that.aiConfidence) &&
            Objects.equals(createdAt, that.createdAt) &&
            Objects.equals(updatedAt, that.updatedAt) &&
            Objects.equals(decisionId, that.decisionId) &&
            Objects.equals(statusHistoryId, that.statusHistoryId) &&
            Objects.equals(customerId, that.customerId) &&
            Objects.equals(transactionId, that.transactionId) &&
            Objects.equals(distinct, that.distinct)
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(
            id,
            externalId,
            type,
            status,
            priority,
            amount,
            merchant,
            errorCode,
            autoRetryCount,
            isRecurring,
            installmentNumber,
            installmentsTotal,
            amountDue,
            daysOverdue,
            reason,
            daysSincePurchase,
            isInstallmentPlan,
            installmentsPaid,
            aiRecommendation,
            aiConfidence,
            createdAt,
            updatedAt,
            decisionId,
            statusHistoryId,
            customerId,
            transactionId,
            distinct
        );
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "IssueCriteria{" +
            optionalId().map(f -> "id=" + f + ", ").orElse("") +
            optionalExternalId().map(f -> "externalId=" + f + ", ").orElse("") +
            optionalType().map(f -> "type=" + f + ", ").orElse("") +
            optionalStatus().map(f -> "status=" + f + ", ").orElse("") +
            optionalPriority().map(f -> "priority=" + f + ", ").orElse("") +
            optionalAmount().map(f -> "amount=" + f + ", ").orElse("") +
            optionalMerchant().map(f -> "merchant=" + f + ", ").orElse("") +
            optionalErrorCode().map(f -> "errorCode=" + f + ", ").orElse("") +
            optionalAutoRetryCount().map(f -> "autoRetryCount=" + f + ", ").orElse("") +
            optionalIsRecurring().map(f -> "isRecurring=" + f + ", ").orElse("") +
            optionalInstallmentNumber().map(f -> "installmentNumber=" + f + ", ").orElse("") +
            optionalInstallmentsTotal().map(f -> "installmentsTotal=" + f + ", ").orElse("") +
            optionalAmountDue().map(f -> "amountDue=" + f + ", ").orElse("") +
            optionalDaysOverdue().map(f -> "daysOverdue=" + f + ", ").orElse("") +
            optionalReason().map(f -> "reason=" + f + ", ").orElse("") +
            optionalDaysSincePurchase().map(f -> "daysSincePurchase=" + f + ", ").orElse("") +
            optionalIsInstallmentPlan().map(f -> "isInstallmentPlan=" + f + ", ").orElse("") +
            optionalInstallmentsPaid().map(f -> "installmentsPaid=" + f + ", ").orElse("") +
            optionalAiRecommendation().map(f -> "aiRecommendation=" + f + ", ").orElse("") +
            optionalAiConfidence().map(f -> "aiConfidence=" + f + ", ").orElse("") +
            optionalCreatedAt().map(f -> "createdAt=" + f + ", ").orElse("") +
            optionalUpdatedAt().map(f -> "updatedAt=" + f + ", ").orElse("") +
            optionalDecisionId().map(f -> "decisionId=" + f + ", ").orElse("") +
            optionalStatusHistoryId().map(f -> "statusHistoryId=" + f + ", ").orElse("") +
            optionalCustomerId().map(f -> "customerId=" + f + ", ").orElse("") +
            optionalTransactionId().map(f -> "transactionId=" + f + ", ").orElse("") +
            optionalDistinct().map(f -> "distinct=" + f + ", ").orElse("") +
        "}";
    }
}
