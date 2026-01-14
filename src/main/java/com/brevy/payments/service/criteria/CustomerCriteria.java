package com.brevy.payments.service.criteria;

import com.brevy.payments.domain.enumeration.RiskScore;
import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;
import org.springdoc.core.annotations.ParameterObject;
import tech.jhipster.service.Criteria;
import tech.jhipster.service.filter.*;

/**
 * Criteria class for the {@link com.brevy.payments.domain.Customer} entity. This class is used
 * in {@link com.brevy.payments.web.rest.CustomerResource} to receive all the possible filtering options from
 * the Http GET request parameters.
 * For example the following could be a valid request:
 * {@code /customers?id.greaterThan=5&attr1.contains=something&attr2.specified=false}
 * As Spring is unable to properly convert the types, unless specific {@link Filter} class are used, we need to use
 * fix type specific filters.
 */
@ParameterObject
@SuppressWarnings("common-java:DuplicatedBlocks")
public class CustomerCriteria implements Serializable, Criteria {

    /**
     * Class for filtering RiskScore
     */
    public static class RiskScoreFilter extends Filter<RiskScore> {

        public RiskScoreFilter() {}

        public RiskScoreFilter(RiskScoreFilter filter) {
            super(filter);
        }

        @Override
        public RiskScoreFilter copy() {
            return new RiskScoreFilter(this);
        }
    }

    @Serial
    private static final long serialVersionUID = 1L;

    private LongFilter id;

    private StringFilter externalId;

    private StringFilter email;

    private StringFilter name;

    private LocalDateFilter accountCreated;

    private IntegerFilter lifetimeTransactions;

    private BigDecimalFilter lifetimeSpend;

    private IntegerFilter successfulPayments;

    private IntegerFilter failedPayments;

    private IntegerFilter disputesFiled;

    private IntegerFilter disputesWon;

    private IntegerFilter currentInstallmentPlans;

    private RiskScoreFilter riskScore;

    private LongFilter transactionsId;

    private LongFilter issuesId;

    private Boolean distinct;

    public CustomerCriteria() {}

    public CustomerCriteria(CustomerCriteria other) {
        this.id = other.optionalId().map(LongFilter::copy).orElse(null);
        this.externalId = other.optionalExternalId().map(StringFilter::copy).orElse(null);
        this.email = other.optionalEmail().map(StringFilter::copy).orElse(null);
        this.name = other.optionalName().map(StringFilter::copy).orElse(null);
        this.accountCreated = other.optionalAccountCreated().map(LocalDateFilter::copy).orElse(null);
        this.lifetimeTransactions = other.optionalLifetimeTransactions().map(IntegerFilter::copy).orElse(null);
        this.lifetimeSpend = other.optionalLifetimeSpend().map(BigDecimalFilter::copy).orElse(null);
        this.successfulPayments = other.optionalSuccessfulPayments().map(IntegerFilter::copy).orElse(null);
        this.failedPayments = other.optionalFailedPayments().map(IntegerFilter::copy).orElse(null);
        this.disputesFiled = other.optionalDisputesFiled().map(IntegerFilter::copy).orElse(null);
        this.disputesWon = other.optionalDisputesWon().map(IntegerFilter::copy).orElse(null);
        this.currentInstallmentPlans = other.optionalCurrentInstallmentPlans().map(IntegerFilter::copy).orElse(null);
        this.riskScore = other.optionalRiskScore().map(RiskScoreFilter::copy).orElse(null);
        this.transactionsId = other.optionalTransactionsId().map(LongFilter::copy).orElse(null);
        this.issuesId = other.optionalIssuesId().map(LongFilter::copy).orElse(null);
        this.distinct = other.distinct;
    }

    @Override
    public CustomerCriteria copy() {
        return new CustomerCriteria(this);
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

    public StringFilter getEmail() {
        return email;
    }

    public Optional<StringFilter> optionalEmail() {
        return Optional.ofNullable(email);
    }

    public StringFilter email() {
        if (email == null) {
            setEmail(new StringFilter());
        }
        return email;
    }

    public void setEmail(StringFilter email) {
        this.email = email;
    }

    public StringFilter getName() {
        return name;
    }

    public Optional<StringFilter> optionalName() {
        return Optional.ofNullable(name);
    }

    public StringFilter name() {
        if (name == null) {
            setName(new StringFilter());
        }
        return name;
    }

    public void setName(StringFilter name) {
        this.name = name;
    }

    public LocalDateFilter getAccountCreated() {
        return accountCreated;
    }

    public Optional<LocalDateFilter> optionalAccountCreated() {
        return Optional.ofNullable(accountCreated);
    }

    public LocalDateFilter accountCreated() {
        if (accountCreated == null) {
            setAccountCreated(new LocalDateFilter());
        }
        return accountCreated;
    }

    public void setAccountCreated(LocalDateFilter accountCreated) {
        this.accountCreated = accountCreated;
    }

    public IntegerFilter getLifetimeTransactions() {
        return lifetimeTransactions;
    }

    public Optional<IntegerFilter> optionalLifetimeTransactions() {
        return Optional.ofNullable(lifetimeTransactions);
    }

    public IntegerFilter lifetimeTransactions() {
        if (lifetimeTransactions == null) {
            setLifetimeTransactions(new IntegerFilter());
        }
        return lifetimeTransactions;
    }

    public void setLifetimeTransactions(IntegerFilter lifetimeTransactions) {
        this.lifetimeTransactions = lifetimeTransactions;
    }

    public BigDecimalFilter getLifetimeSpend() {
        return lifetimeSpend;
    }

    public Optional<BigDecimalFilter> optionalLifetimeSpend() {
        return Optional.ofNullable(lifetimeSpend);
    }

    public BigDecimalFilter lifetimeSpend() {
        if (lifetimeSpend == null) {
            setLifetimeSpend(new BigDecimalFilter());
        }
        return lifetimeSpend;
    }

    public void setLifetimeSpend(BigDecimalFilter lifetimeSpend) {
        this.lifetimeSpend = lifetimeSpend;
    }

    public IntegerFilter getSuccessfulPayments() {
        return successfulPayments;
    }

    public Optional<IntegerFilter> optionalSuccessfulPayments() {
        return Optional.ofNullable(successfulPayments);
    }

    public IntegerFilter successfulPayments() {
        if (successfulPayments == null) {
            setSuccessfulPayments(new IntegerFilter());
        }
        return successfulPayments;
    }

    public void setSuccessfulPayments(IntegerFilter successfulPayments) {
        this.successfulPayments = successfulPayments;
    }

    public IntegerFilter getFailedPayments() {
        return failedPayments;
    }

    public Optional<IntegerFilter> optionalFailedPayments() {
        return Optional.ofNullable(failedPayments);
    }

    public IntegerFilter failedPayments() {
        if (failedPayments == null) {
            setFailedPayments(new IntegerFilter());
        }
        return failedPayments;
    }

    public void setFailedPayments(IntegerFilter failedPayments) {
        this.failedPayments = failedPayments;
    }

    public IntegerFilter getDisputesFiled() {
        return disputesFiled;
    }

    public Optional<IntegerFilter> optionalDisputesFiled() {
        return Optional.ofNullable(disputesFiled);
    }

    public IntegerFilter disputesFiled() {
        if (disputesFiled == null) {
            setDisputesFiled(new IntegerFilter());
        }
        return disputesFiled;
    }

    public void setDisputesFiled(IntegerFilter disputesFiled) {
        this.disputesFiled = disputesFiled;
    }

    public IntegerFilter getDisputesWon() {
        return disputesWon;
    }

    public Optional<IntegerFilter> optionalDisputesWon() {
        return Optional.ofNullable(disputesWon);
    }

    public IntegerFilter disputesWon() {
        if (disputesWon == null) {
            setDisputesWon(new IntegerFilter());
        }
        return disputesWon;
    }

    public void setDisputesWon(IntegerFilter disputesWon) {
        this.disputesWon = disputesWon;
    }

    public IntegerFilter getCurrentInstallmentPlans() {
        return currentInstallmentPlans;
    }

    public Optional<IntegerFilter> optionalCurrentInstallmentPlans() {
        return Optional.ofNullable(currentInstallmentPlans);
    }

    public IntegerFilter currentInstallmentPlans() {
        if (currentInstallmentPlans == null) {
            setCurrentInstallmentPlans(new IntegerFilter());
        }
        return currentInstallmentPlans;
    }

    public void setCurrentInstallmentPlans(IntegerFilter currentInstallmentPlans) {
        this.currentInstallmentPlans = currentInstallmentPlans;
    }

    public RiskScoreFilter getRiskScore() {
        return riskScore;
    }

    public Optional<RiskScoreFilter> optionalRiskScore() {
        return Optional.ofNullable(riskScore);
    }

    public RiskScoreFilter riskScore() {
        if (riskScore == null) {
            setRiskScore(new RiskScoreFilter());
        }
        return riskScore;
    }

    public void setRiskScore(RiskScoreFilter riskScore) {
        this.riskScore = riskScore;
    }

    public LongFilter getTransactionsId() {
        return transactionsId;
    }

    public Optional<LongFilter> optionalTransactionsId() {
        return Optional.ofNullable(transactionsId);
    }

    public LongFilter transactionsId() {
        if (transactionsId == null) {
            setTransactionsId(new LongFilter());
        }
        return transactionsId;
    }

    public void setTransactionsId(LongFilter transactionsId) {
        this.transactionsId = transactionsId;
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
        final CustomerCriteria that = (CustomerCriteria) o;
        return (
            Objects.equals(id, that.id) &&
            Objects.equals(externalId, that.externalId) &&
            Objects.equals(email, that.email) &&
            Objects.equals(name, that.name) &&
            Objects.equals(accountCreated, that.accountCreated) &&
            Objects.equals(lifetimeTransactions, that.lifetimeTransactions) &&
            Objects.equals(lifetimeSpend, that.lifetimeSpend) &&
            Objects.equals(successfulPayments, that.successfulPayments) &&
            Objects.equals(failedPayments, that.failedPayments) &&
            Objects.equals(disputesFiled, that.disputesFiled) &&
            Objects.equals(disputesWon, that.disputesWon) &&
            Objects.equals(currentInstallmentPlans, that.currentInstallmentPlans) &&
            Objects.equals(riskScore, that.riskScore) &&
            Objects.equals(transactionsId, that.transactionsId) &&
            Objects.equals(issuesId, that.issuesId) &&
            Objects.equals(distinct, that.distinct)
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(
            id,
            externalId,
            email,
            name,
            accountCreated,
            lifetimeTransactions,
            lifetimeSpend,
            successfulPayments,
            failedPayments,
            disputesFiled,
            disputesWon,
            currentInstallmentPlans,
            riskScore,
            transactionsId,
            issuesId,
            distinct
        );
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "CustomerCriteria{" +
            optionalId().map(f -> "id=" + f + ", ").orElse("") +
            optionalExternalId().map(f -> "externalId=" + f + ", ").orElse("") +
            optionalEmail().map(f -> "email=" + f + ", ").orElse("") +
            optionalName().map(f -> "name=" + f + ", ").orElse("") +
            optionalAccountCreated().map(f -> "accountCreated=" + f + ", ").orElse("") +
            optionalLifetimeTransactions().map(f -> "lifetimeTransactions=" + f + ", ").orElse("") +
            optionalLifetimeSpend().map(f -> "lifetimeSpend=" + f + ", ").orElse("") +
            optionalSuccessfulPayments().map(f -> "successfulPayments=" + f + ", ").orElse("") +
            optionalFailedPayments().map(f -> "failedPayments=" + f + ", ").orElse("") +
            optionalDisputesFiled().map(f -> "disputesFiled=" + f + ", ").orElse("") +
            optionalDisputesWon().map(f -> "disputesWon=" + f + ", ").orElse("") +
            optionalCurrentInstallmentPlans().map(f -> "currentInstallmentPlans=" + f + ", ").orElse("") +
            optionalRiskScore().map(f -> "riskScore=" + f + ", ").orElse("") +
            optionalTransactionsId().map(f -> "transactionsId=" + f + ", ").orElse("") +
            optionalIssuesId().map(f -> "issuesId=" + f + ", ").orElse("") +
            optionalDistinct().map(f -> "distinct=" + f + ", ").orElse("") +
        "}";
    }
}
