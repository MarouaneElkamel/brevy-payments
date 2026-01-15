package com.brevy.payments.service.dto;

import com.brevy.payments.domain.enumeration.TakenAction;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * DTO for human review decisions on AI recommendations.
 */
@Schema(description = "Human review decision for an issue.")
public class HumanReviewDecisionDTO implements Serializable {

    @NotNull
    @Schema(description = "The action taken by the human reviewer", requiredMode = Schema.RequiredMode.REQUIRED)
    private TakenAction takenAction;

    @Schema(description = "Optional reasoning provided by the human reviewer")
    private String reasoning;

    @NotNull
    @Schema(description = "Whether the human agreed with the AI recommendation", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean agreedWithAi;

    @Schema(description = "Whether the human modified the AI recommendation")
    private Boolean modifiedAiRecommendation;

    public TakenAction getTakenAction() {
        return takenAction;
    }

    public void setTakenAction(TakenAction takenAction) {
        this.takenAction = takenAction;
    }

    public String getReasoning() {
        return reasoning;
    }

    public void setReasoning(String reasoning) {
        this.reasoning = reasoning;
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

    @Override
    public String toString() {
        return (
            "HumanReviewDecisionDTO{" +
            "takenAction=" +
            takenAction +
            ", reasoning='" +
            reasoning +
            '\'' +
            ", agreedWithAi=" +
            agreedWithAi +
            ", modifiedAiRecommendation=" +
            modifiedAiRecommendation +
            '}'
        );
    }
}
