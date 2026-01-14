package com.brevy.payments.service.dto;

import com.brevy.payments.domain.enumeration.DecisionSource;
import com.brevy.payments.domain.enumeration.RecommendationAction;
import com.brevy.payments.domain.enumeration.TakenAction;
import jakarta.persistence.Lob;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

/**
 * A DTO for the {@link com.brevy.payments.domain.Decision} entity.
 */
@SuppressWarnings("common-java:DuplicatedBlocks")
public class DecisionDTO implements Serializable {

    private Long id;

    @NotNull
    private DecisionSource decisionSource;

    @NotNull
    private TakenAction finalAction;

    private RecommendationAction originalAiRecommendation;

    private Double originalAiConfidence;

    @Lob
    private String reasoning;

    private Boolean isHumanOverride;

    private Instant decidedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public DecisionSource getDecisionSource() {
        return decisionSource;
    }

    public void setDecisionSource(DecisionSource decisionSource) {
        this.decisionSource = decisionSource;
    }

    public TakenAction getFinalAction() {
        return finalAction;
    }

    public void setFinalAction(TakenAction finalAction) {
        this.finalAction = finalAction;
    }

    public RecommendationAction getOriginalAiRecommendation() {
        return originalAiRecommendation;
    }

    public void setOriginalAiRecommendation(RecommendationAction originalAiRecommendation) {
        this.originalAiRecommendation = originalAiRecommendation;
    }

    public Double getOriginalAiConfidence() {
        return originalAiConfidence;
    }

    public void setOriginalAiConfidence(Double originalAiConfidence) {
        this.originalAiConfidence = originalAiConfidence;
    }

    public String getReasoning() {
        return reasoning;
    }

    public void setReasoning(String reasoning) {
        this.reasoning = reasoning;
    }

    public Boolean getIsHumanOverride() {
        return isHumanOverride;
    }

    public void setIsHumanOverride(Boolean isHumanOverride) {
        this.isHumanOverride = isHumanOverride;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }

    public void setDecidedAt(Instant decidedAt) {
        this.decidedAt = decidedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DecisionDTO)) {
            return false;
        }

        DecisionDTO decisionDTO = (DecisionDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, decisionDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "DecisionDTO{" +
            "id=" + getId() +
            ", decisionSource='" + getDecisionSource() + "'" +
            ", finalAction='" + getFinalAction() + "'" +
            ", originalAiRecommendation='" + getOriginalAiRecommendation() + "'" +
            ", originalAiConfidence=" + getOriginalAiConfidence() +
            ", reasoning='" + getReasoning() + "'" +
            ", isHumanOverride='" + getIsHumanOverride() + "'" +
            ", decidedAt='" + getDecidedAt() + "'" +
            "}";
    }
}
