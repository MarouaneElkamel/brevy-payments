package com.brevy.payments.service.dto;

import com.brevy.payments.domain.enumeration.IssueType;
import com.brevy.payments.domain.enumeration.Priority;
import com.brevy.payments.domain.enumeration.RecommendationAction;
import com.brevy.payments.domain.enumeration.TakenAction;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * DTO for review feedback events sent to Kafka for AI learning.
 */
public class ReviewFeedbackEventDTO implements Serializable {

    private Long issueId;
    private String externalId;
    private IssueType issueType;
    private Priority priority;
    private BigDecimal amount;
    private Integer daysOverdue;
    private RecommendationAction aiRecommendation;
    private Double aiConfidence;
    private String aiReasoning;
    private TakenAction humanAction;
    private String humanReasoning;
    private Boolean agreedWithAi;
    private Boolean modifiedAiRecommendation;
    private Instant reviewedAt;

    // Constructors
    public ReviewFeedbackEventDTO() {}

    // Getters and Setters
    public Long getIssueId() {
        return issueId;
    }

    public void setIssueId(Long issueId) {
        this.issueId = issueId;
    }

    public String getExternalId() {
        return externalId;
    }

    public void setExternalId(String externalId) {
        this.externalId = externalId;
    }

    public IssueType getIssueType() {
        return issueType;
    }

    public void setIssueType(IssueType issueType) {
        this.issueType = issueType;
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

    public Integer getDaysOverdue() {
        return daysOverdue;
    }

    public void setDaysOverdue(Integer daysOverdue) {
        this.daysOverdue = daysOverdue;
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

    public TakenAction getHumanAction() {
        return humanAction;
    }

    public void setHumanAction(TakenAction humanAction) {
        this.humanAction = humanAction;
    }

    public String getHumanReasoning() {
        return humanReasoning;
    }

    public void setHumanReasoning(String humanReasoning) {
        this.humanReasoning = humanReasoning;
    }

    public Boolean getAgreedWithAi() {
        return agreedWithAi;
    }

    public void setAgreedWithAi(Boolean agreedWithAi) {
        this.agreedWithAi = agreedWithAi;
    }

    public Boolean getModifiedAiRecommendation() {
        return modifiedAiRecommendation;
    }

    public void setModifiedAiRecommendation(Boolean modifiedAiRecommendation) {
        this.modifiedAiRecommendation = modifiedAiRecommendation;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(Instant reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    @Override
    public String toString() {
        return (
            "ReviewFeedbackEventDTO{" +
            "issueId=" +
            issueId +
            ", externalId='" +
            externalId +
            '\'' +
            ", issueType=" +
            issueType +
            ", priority=" +
            priority +
            ", amount=" +
            amount +
            ", daysOverdue=" +
            daysOverdue +
            ", aiRecommendation=" +
            aiRecommendation +
            ", aiConfidence=" +
            aiConfidence +
            ", humanAction=" +
            humanAction +
            ", agreedWithAi=" +
            agreedWithAi +
            ", modifiedAiRecommendation=" +
            modifiedAiRecommendation +
            ", reviewedAt=" +
            reviewedAt +
            '}'
        );
    }
}
