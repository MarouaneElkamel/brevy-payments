package com.brevy.payments.service.dto;

import com.brevy.payments.domain.enumeration.IssueStatus;
import com.brevy.payments.domain.enumeration.IssueType;
import com.brevy.payments.domain.enumeration.Priority;
import com.brevy.payments.domain.enumeration.RecommendationAction;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Lob;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * A DTO for the {@link com.brevy.payments.domain.Issue} entity.
 */
@Schema(description = "Core Issue entity.")
@SuppressWarnings("common-java:DuplicatedBlocks")
public class IssueDTO implements Serializable {

    private Long id;

    @NotNull
    private String externalId;

    @NotNull
    private IssueType type;

    @NotNull
    private IssueStatus status;

    @NotNull
    private Priority priority;

    private BigDecimal amount;

    private String merchant;

    private String errorCode;

    private Integer autoRetryCount;

    private Boolean isRecurring;

    private Integer installmentNumber;

    private Integer installmentsTotal;

    private BigDecimal amountDue;

    private Integer daysOverdue;

    private String reason;

    private Integer daysSincePurchase;

    private Boolean isInstallmentPlan;

    private Integer installmentsPaid;

    private RecommendationAction aiRecommendation;

    private Double aiConfidence;

    @Lob
    private String aiReasoning;

    @NotNull
    private Instant createdAt;

    private Instant updatedAt;

    private DecisionDTO decision;

    private CustomerDTO customer;

    private TransactionDTO transaction;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getExternalId() {
        return externalId;
    }

    public void setExternalId(String externalId) {
        this.externalId = externalId;
    }

    public IssueType getType() {
        return type;
    }

    public void setType(IssueType type) {
        this.type = type;
    }

    public IssueStatus getStatus() {
        return status;
    }

    public void setStatus(IssueStatus status) {
        this.status = status;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getMerchant() {
        return merchant;
    }

    public void setMerchant(String merchant) {
        this.merchant = merchant;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public Integer getAutoRetryCount() {
        return autoRetryCount;
    }

    public void setAutoRetryCount(Integer autoRetryCount) {
        this.autoRetryCount = autoRetryCount;
    }

    public Boolean getIsRecurring() {
        return isRecurring;
    }

    public void setIsRecurring(Boolean isRecurring) {
        this.isRecurring = isRecurring;
    }

    public Integer getInstallmentNumber() {
        return installmentNumber;
    }

    public void setInstallmentNumber(Integer installmentNumber) {
        this.installmentNumber = installmentNumber;
    }

    public Integer getInstallmentsTotal() {
        return installmentsTotal;
    }

    public void setInstallmentsTotal(Integer installmentsTotal) {
        this.installmentsTotal = installmentsTotal;
    }

    public BigDecimal getAmountDue() {
        return amountDue;
    }

    public void setAmountDue(BigDecimal amountDue) {
        this.amountDue = amountDue;
    }

    public Integer getDaysOverdue() {
        return daysOverdue;
    }

    public void setDaysOverdue(Integer daysOverdue) {
        this.daysOverdue = daysOverdue;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Integer getDaysSincePurchase() {
        return daysSincePurchase;
    }

    public void setDaysSincePurchase(Integer daysSincePurchase) {
        this.daysSincePurchase = daysSincePurchase;
    }

    public Boolean getIsInstallmentPlan() {
        return isInstallmentPlan;
    }

    public void setIsInstallmentPlan(Boolean isInstallmentPlan) {
        this.isInstallmentPlan = isInstallmentPlan;
    }

    public Integer getInstallmentsPaid() {
        return installmentsPaid;
    }

    public void setInstallmentsPaid(Integer installmentsPaid) {
        this.installmentsPaid = installmentsPaid;
    }

    public RecommendationAction getAiRecommendation() {
        return aiRecommendation;
    }

    public void setAiRecommendation(RecommendationAction aiRecommendation) {
        this.aiRecommendation = aiRecommendation;
    }

    public Double getAiConfidence() {
        return aiConfidence;
    }

    public void setAiConfidence(Double aiConfidence) {
        this.aiConfidence = aiConfidence;
    }

    public String getAiReasoning() {
        return aiReasoning;
    }

    public void setAiReasoning(String aiReasoning) {
        this.aiReasoning = aiReasoning;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public DecisionDTO getDecision() {
        return decision;
    }

    public void setDecision(DecisionDTO decision) {
        this.decision = decision;
    }

    public CustomerDTO getCustomer() {
        return customer;
    }

    public void setCustomer(CustomerDTO customer) {
        this.customer = customer;
    }

    public TransactionDTO getTransaction() {
        return transaction;
    }

    public void setTransaction(TransactionDTO transaction) {
        this.transaction = transaction;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof IssueDTO)) {
            return false;
        }

        IssueDTO issueDTO = (IssueDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, issueDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "IssueDTO{" +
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
            ", decision=" + getDecision() +
            ", customer=" + getCustomer() +
            ", transaction=" + getTransaction() +
            "}";
    }
}
