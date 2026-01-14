package com.brevy.payments.domain;

import com.brevy.payments.domain.enumeration.IssueStatus;
import com.brevy.payments.domain.enumeration.IssueType;
import com.brevy.payments.domain.enumeration.Priority;
import com.brevy.payments.domain.enumeration.RecommendationAction;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * Core Issue entity.
 */
@Entity
@Table(name = "issue")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@SuppressWarnings("common-java:DuplicatedBlocks")
public class Issue implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @NotNull
    @Column(name = "external_id", nullable = false, unique = true)
    private String externalId;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private IssueType type;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private IssueStatus status;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false)
    private Priority priority;

    @Column(name = "amount", precision = 21, scale = 2)
    private BigDecimal amount;

    @Column(name = "merchant")
    private String merchant;

    @Column(name = "error_code")
    private String errorCode;

    @Column(name = "auto_retry_count")
    private Integer autoRetryCount;

    @Column(name = "is_recurring")
    private Boolean isRecurring;

    @Column(name = "installment_number")
    private Integer installmentNumber;

    @Column(name = "installments_total")
    private Integer installmentsTotal;

    @Column(name = "amount_due", precision = 21, scale = 2)
    private BigDecimal amountDue;

    @Column(name = "days_overdue")
    private Integer daysOverdue;

    @Column(name = "reason")
    private String reason;

    @Column(name = "days_since_purchase")
    private Integer daysSincePurchase;

    @Column(name = "is_installment_plan")
    private Boolean isInstallmentPlan;

    @Column(name = "installments_paid")
    private Integer installmentsPaid;

    @Convert(converter = com.brevy.payments.domain.converter.RecommendationActionConverter.class)
    @Column(name = "ai_recommendation")
    private RecommendationAction aiRecommendation;

    @Column(name = "ai_confidence")
    private Double aiConfidence;

    @Lob
    @Column(name = "ai_reasoning")
    private String aiReasoning;

    @NotNull
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @JsonIgnoreProperties(value = { "issue" }, allowSetters = true)
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(unique = true)
    private Decision decision;

    @OneToMany(fetch = FetchType.LAZY, mappedBy = "issue")
    @Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
    @JsonIgnoreProperties(value = { "issue" }, allowSetters = true)
    private Set<StatusHistory> statusHistories = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnoreProperties(value = { "transactions", "issues" }, allowSetters = true)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnoreProperties(value = { "installmentPlan", "shipping", "subscription", "customer", "issues" }, allowSetters = true)
    private Transaction transaction;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Long getId() {
        return this.id;
    }

    public Issue id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getExternalId() {
        return this.externalId;
    }

    public Issue externalId(String externalId) {
        this.setExternalId(externalId);
        return this;
    }

    public void setExternalId(String externalId) {
        this.externalId = externalId;
    }

    public IssueType getType() {
        return this.type;
    }

    public Issue type(IssueType type) {
        this.setType(type);
        return this;
    }

    public void setType(IssueType type) {
        this.type = type;
    }

    public IssueStatus getStatus() {
        return this.status;
    }

    public Issue status(IssueStatus status) {
        this.setStatus(status);
        return this;
    }

    public void setStatus(IssueStatus status) {
        this.status = status;
    }

    public Priority getPriority() {
        return this.priority;
    }

    public Issue priority(Priority priority) {
        this.setPriority(priority);
        return this;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public BigDecimal getAmount() {
        return this.amount;
    }

    public Issue amount(BigDecimal amount) {
        this.setAmount(amount);
        return this;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getMerchant() {
        return this.merchant;
    }

    public Issue merchant(String merchant) {
        this.setMerchant(merchant);
        return this;
    }

    public void setMerchant(String merchant) {
        this.merchant = merchant;
    }

    public String getErrorCode() {
        return this.errorCode;
    }

    public Issue errorCode(String errorCode) {
        this.setErrorCode(errorCode);
        return this;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public Integer getAutoRetryCount() {
        return this.autoRetryCount;
    }

    public Issue autoRetryCount(Integer autoRetryCount) {
        this.setAutoRetryCount(autoRetryCount);
        return this;
    }

    public void setAutoRetryCount(Integer autoRetryCount) {
        this.autoRetryCount = autoRetryCount;
    }

    public Boolean getIsRecurring() {
        return this.isRecurring;
    }

    public Issue isRecurring(Boolean isRecurring) {
        this.setIsRecurring(isRecurring);
        return this;
    }

    public void setIsRecurring(Boolean isRecurring) {
        this.isRecurring = isRecurring;
    }

    public Integer getInstallmentNumber() {
        return this.installmentNumber;
    }

    public Issue installmentNumber(Integer installmentNumber) {
        this.setInstallmentNumber(installmentNumber);
        return this;
    }

    public void setInstallmentNumber(Integer installmentNumber) {
        this.installmentNumber = installmentNumber;
    }

    public Integer getInstallmentsTotal() {
        return this.installmentsTotal;
    }

    public Issue installmentsTotal(Integer installmentsTotal) {
        this.setInstallmentsTotal(installmentsTotal);
        return this;
    }

    public void setInstallmentsTotal(Integer installmentsTotal) {
        this.installmentsTotal = installmentsTotal;
    }

    public BigDecimal getAmountDue() {
        return this.amountDue;
    }

    public Issue amountDue(BigDecimal amountDue) {
        this.setAmountDue(amountDue);
        return this;
    }

    public void setAmountDue(BigDecimal amountDue) {
        this.amountDue = amountDue;
    }

    public Integer getDaysOverdue() {
        return this.daysOverdue;
    }

    public Issue daysOverdue(Integer daysOverdue) {
        this.setDaysOverdue(daysOverdue);
        return this;
    }

    public void setDaysOverdue(Integer daysOverdue) {
        this.daysOverdue = daysOverdue;
    }

    public String getReason() {
        return this.reason;
    }

    public Issue reason(String reason) {
        this.setReason(reason);
        return this;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Integer getDaysSincePurchase() {
        return this.daysSincePurchase;
    }

    public Issue daysSincePurchase(Integer daysSincePurchase) {
        this.setDaysSincePurchase(daysSincePurchase);
        return this;
    }

    public void setDaysSincePurchase(Integer daysSincePurchase) {
        this.daysSincePurchase = daysSincePurchase;
    }

    public Boolean getIsInstallmentPlan() {
        return this.isInstallmentPlan;
    }

    public Issue isInstallmentPlan(Boolean isInstallmentPlan) {
        this.setIsInstallmentPlan(isInstallmentPlan);
        return this;
    }

    public void setIsInstallmentPlan(Boolean isInstallmentPlan) {
        this.isInstallmentPlan = isInstallmentPlan;
    }

    public Integer getInstallmentsPaid() {
        return this.installmentsPaid;
    }

    public Issue installmentsPaid(Integer installmentsPaid) {
        this.setInstallmentsPaid(installmentsPaid);
        return this;
    }

    public void setInstallmentsPaid(Integer installmentsPaid) {
        this.installmentsPaid = installmentsPaid;
    }

    public RecommendationAction getAiRecommendation() {
        return this.aiRecommendation;
    }

    public Issue aiRecommendation(RecommendationAction aiRecommendation) {
        this.setAiRecommendation(aiRecommendation);
        return this;
    }

    public void setAiRecommendation(RecommendationAction aiRecommendation) {
        this.aiRecommendation = aiRecommendation;
    }

    public Double getAiConfidence() {
        return this.aiConfidence;
    }

    public Issue aiConfidence(Double aiConfidence) {
        this.setAiConfidence(aiConfidence);
        return this;
    }

    public void setAiConfidence(Double aiConfidence) {
        this.aiConfidence = aiConfidence;
    }

    public String getAiReasoning() {
        return this.aiReasoning;
    }

    public Issue aiReasoning(String aiReasoning) {
        this.setAiReasoning(aiReasoning);
        return this;
    }

    public void setAiReasoning(String aiReasoning) {
        this.aiReasoning = aiReasoning;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public Issue createdAt(Instant createdAt) {
        this.setCreatedAt(createdAt);
        return this;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return this.updatedAt;
    }

    public Issue updatedAt(Instant updatedAt) {
        this.setUpdatedAt(updatedAt);
        return this;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Decision getDecision() {
        return this.decision;
    }

    public void setDecision(Decision decision) {
        this.decision = decision;
    }

    public Issue decision(Decision decision) {
        this.setDecision(decision);
        return this;
    }

    public Set<StatusHistory> getStatusHistories() {
        return this.statusHistories;
    }

    public void setStatusHistories(Set<StatusHistory> statusHistories) {
        if (this.statusHistories != null) {
            this.statusHistories.forEach(i -> i.setIssue(null));
        }
        if (statusHistories != null) {
            statusHistories.forEach(i -> i.setIssue(this));
        }
        this.statusHistories = statusHistories;
    }

    public Issue statusHistories(Set<StatusHistory> statusHistories) {
        this.setStatusHistories(statusHistories);
        return this;
    }

    public Issue addStatusHistory(StatusHistory statusHistory) {
        this.statusHistories.add(statusHistory);
        statusHistory.setIssue(this);
        return this;
    }

    public Issue removeStatusHistory(StatusHistory statusHistory) {
        this.statusHistories.remove(statusHistory);
        statusHistory.setIssue(null);
        return this;
    }

    public Customer getCustomer() {
        return this.customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public Issue customer(Customer customer) {
        this.setCustomer(customer);
        return this;
    }

    public Transaction getTransaction() {
        return this.transaction;
    }

    public void setTransaction(Transaction transaction) {
        this.transaction = transaction;
    }

    public Issue transaction(Transaction transaction) {
        this.setTransaction(transaction);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Issue)) {
            return false;
        }
        return getId() != null && getId().equals(((Issue) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "Issue{" +
            "id=" + getId() +
            ", externalId='" + getExternalId() + "'" +
            ", type='" + getType() + "'" +
            ", status='" + getStatus() + "'" +
            ", priority='" + getPriority() + "'" +
            ", amount=" + getAmount() +
            ", merchant='" + getMerchant() + "'" +
            ", errorCode='" + getErrorCode() + "'" +
            ", autoRetryCount=" + getAutoRetryCount() +
            ", isRecurring='" + getIsRecurring() + "'" +
            ", installmentNumber=" + getInstallmentNumber() +
            ", installmentsTotal=" + getInstallmentsTotal() +
            ", amountDue=" + getAmountDue() +
            ", daysOverdue=" + getDaysOverdue() +
            ", reason='" + getReason() + "'" +
            ", daysSincePurchase=" + getDaysSincePurchase() +
            ", isInstallmentPlan='" + getIsInstallmentPlan() + "'" +
            ", installmentsPaid=" + getInstallmentsPaid() +
            ", aiRecommendation='" + getAiRecommendation() + "'" +
            ", aiConfidence=" + getAiConfidence() +
            ", aiReasoning='" + getAiReasoning() + "'" +
            ", createdAt='" + getCreatedAt() + "'" +
            ", updatedAt='" + getUpdatedAt() + "'" +
            "}";
    }
}
