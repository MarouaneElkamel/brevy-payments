package com.brevy.payments.domain;

import com.brevy.payments.domain.enumeration.DecisionSource;
import com.brevy.payments.domain.enumeration.RecommendationAction;
import com.brevy.payments.domain.enumeration.TakenAction;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * A Decision.
 */
@Entity
@Table(name = "decision")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@SuppressWarnings("common-java:DuplicatedBlocks")
public class Decision implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "decision_source", nullable = false)
    private DecisionSource decisionSource;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "final_action", nullable = false)
    private TakenAction finalAction;

    @Convert(converter = com.brevy.payments.domain.converter.RecommendationActionConverter.class)
    @Column(name = "original_ai_recommendation")
    private RecommendationAction originalAiRecommendation;

    @Column(name = "original_ai_confidence")
    private Double originalAiConfidence;

    @Lob
    @Column(name = "reasoning")
    private String reasoning;

    @Column(name = "is_human_override")
    private Boolean isHumanOverride;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @JsonIgnoreProperties(value = { "decision", "statusHistories", "customer", "transaction" }, allowSetters = true)
    @OneToOne(fetch = FetchType.LAZY, mappedBy = "decision")
    private Issue issue;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Long getId() {
        return this.id;
    }

    public Decision id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public DecisionSource getDecisionSource() {
        return this.decisionSource;
    }

    public Decision decisionSource(DecisionSource decisionSource) {
        this.setDecisionSource(decisionSource);
        return this;
    }

    public void setDecisionSource(DecisionSource decisionSource) {
        this.decisionSource = decisionSource;
    }

    public TakenAction getFinalAction() {
        return this.finalAction;
    }

    public Decision finalAction(TakenAction finalAction) {
        this.setFinalAction(finalAction);
        return this;
    }

    public void setFinalAction(TakenAction finalAction) {
        this.finalAction = finalAction;
    }

    public RecommendationAction getOriginalAiRecommendation() {
        return this.originalAiRecommendation;
    }

    public Decision originalAiRecommendation(RecommendationAction originalAiRecommendation) {
        this.setOriginalAiRecommendation(originalAiRecommendation);
        return this;
    }

    public void setOriginalAiRecommendation(RecommendationAction originalAiRecommendation) {
        this.originalAiRecommendation = originalAiRecommendation;
    }

    public Double getOriginalAiConfidence() {
        return this.originalAiConfidence;
    }

    public Decision originalAiConfidence(Double originalAiConfidence) {
        this.setOriginalAiConfidence(originalAiConfidence);
        return this;
    }

    public void setOriginalAiConfidence(Double originalAiConfidence) {
        this.originalAiConfidence = originalAiConfidence;
    }

    public String getReasoning() {
        return this.reasoning;
    }

    public Decision reasoning(String reasoning) {
        this.setReasoning(reasoning);
        return this;
    }

    public void setReasoning(String reasoning) {
        this.reasoning = reasoning;
    }

    public Boolean getIsHumanOverride() {
        return this.isHumanOverride;
    }

    public Decision isHumanOverride(Boolean isHumanOverride) {
        this.setIsHumanOverride(isHumanOverride);
        return this;
    }

    public void setIsHumanOverride(Boolean isHumanOverride) {
        this.isHumanOverride = isHumanOverride;
    }

    public Instant getDecidedAt() {
        return this.decidedAt;
    }

    public Decision decidedAt(Instant decidedAt) {
        this.setDecidedAt(decidedAt);
        return this;
    }

    public void setDecidedAt(Instant decidedAt) {
        this.decidedAt = decidedAt;
    }

    public Issue getIssue() {
        return this.issue;
    }

    public void setIssue(Issue issue) {
        if (this.issue != null) {
            this.issue.setDecision(null);
        }
        if (issue != null) {
            issue.setDecision(this);
        }
        this.issue = issue;
    }

    public Decision issue(Issue issue) {
        this.setIssue(issue);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Decision)) {
            return false;
        }
        return getId() != null && getId().equals(((Decision) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "Decision{" +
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
