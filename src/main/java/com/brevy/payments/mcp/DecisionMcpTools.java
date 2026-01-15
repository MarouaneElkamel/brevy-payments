package com.brevy.payments.mcp;

import com.brevy.payments.service.DecisionService;
import com.brevy.payments.service.IssueService;
import com.brevy.payments.service.dto.DecisionDTO;
import com.brevy.payments.service.dto.IssueDTO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

/**
 * MCP Tools for Decision operations.
 */
@Component
public class DecisionMcpTools {

    private static final Logger log = LoggerFactory.getLogger(DecisionMcpTools.class);
    private final DecisionService decisionService;
    private final IssueService issueService;
    private final ObjectMapper objectMapper;

    public DecisionMcpTools(DecisionService decisionService, IssueService issueService, ObjectMapper objectMapper) {
        this.decisionService = decisionService;
        this.issueService = issueService;
        this.objectMapper = objectMapper;
    }

    @Tool(description = "Get payment decision by ID")
    public String getDecisionById(@ToolParam(description = "Decision ID") Long decisionId) {
        log.debug("MCP: Getting decision by ID: {}", decisionId);
        try {
            Optional<DecisionDTO> decision = decisionService.findOne(decisionId);
            return decision.isPresent() ? objectMapper.writeValueAsString(decision.orElseThrow()) : "{\"error\":\"Decision not found\"}";
        } catch (JsonProcessingException e) {
            log.error("Error serializing decision", e);
            return "{\"error\":\"Processing error\"}";
        }
    }

    @Tool(description = "List payment decisions with pagination")
    public String listDecisions(
        @ToolParam(description = "Page number (0-based)") Integer page,
        @ToolParam(description = "Page size") Integer size
    ) {
        log.debug("MCP: Listing decisions - page: {}, size: {}", page, size);
        try {
            int p = page != null ? page : 0;
            int s = size != null ? Math.min(size, 100) : 20;
            Page<DecisionDTO> decisions = decisionService.findAll(PageRequest.of(p, s));
            return objectMapper.writeValueAsString(decisions);
        } catch (JsonProcessingException e) {
            log.error("Error serializing decisions", e);
            return "{\"error\":\"Processing error\"}";
        }
    }

    @Tool(
        description = "Create a new payment decision and link it to an issue. " +
            "Required fields: decisionSource (AI|HUMAN), finalAction (RETRY_PAYMENT|MODIFY_PLAN|REFUND|CANCEL_PLAN|REJECT_DISPUTE|NO_ACTION). " +
            "Optional fields: originalAiRecommendation (AUTO_RESOLVE|HUMAN_REVIEW|ESCALATE), originalAiConfidence (0.0-1.0), reasoning (string), isHumanOverride (boolean). " +
            "The decision will be automatically linked to the specified issue."
    )
    public String createDecision(
        @ToolParam(description = "Issue ID to link this decision to") Long issueId,
        @ToolParam(description = "Decision source: AI or HUMAN") String decisionSource,
        @ToolParam(
            description = "Final action: RETRY_PAYMENT, MODIFY_PLAN, REFUND, CANCEL_PLAN, REJECT_DISPUTE, or NO_ACTION"
        ) String finalAction,
        @ToolParam(description = "Optional reasoning for the decision") String reasoning,
        @ToolParam(description = "Optional: Whether this is a human override") Boolean isHumanOverride
    ) {
        log.debug("MCP: Creating decision for issue {} with source: {}, action: {}", issueId, decisionSource, finalAction);
        try {
            // Verify the issue exists
            Optional<IssueDTO> existingIssue = issueService.findOne(issueId);
            if (!existingIssue.isPresent()) {
                return "{\"error\":\"Issue not found\",\"issueId\":" + issueId + "}";
            }

            // Check if issue already has a decision
            if (existingIssue.orElseThrow().getDecision() != null) {
                return (
                    "{\"error\":\"Issue already has a decision\",\"issueId\":" +
                    issueId +
                    ",\"existingDecisionId\":" +
                    existingIssue.orElseThrow().getDecision().getId() +
                    "}"
                );
            }

            // Create the decision DTO
            DecisionDTO decisionDTO = new DecisionDTO();
            decisionDTO.setDecidedAt(Instant.now());

            // Parse and set enums
            try {
                decisionDTO.setDecisionSource(com.brevy.payments.domain.enumeration.DecisionSource.valueOf(decisionSource.toUpperCase()));
            } catch (IllegalArgumentException e) {
                return "{\"error\":\"Invalid decisionSource value. Must be AI or HUMAN\"}";
            }

            try {
                decisionDTO.setFinalAction(com.brevy.payments.domain.enumeration.TakenAction.valueOf(finalAction.toUpperCase()));
            } catch (IllegalArgumentException e) {
                return "{\"error\":\"Invalid finalAction value. Must be RETRY_PAYMENT, MODIFY_PLAN, REFUND, CANCEL_PLAN, REJECT_DISPUTE, or NO_ACTION\"}";
            }

            decisionDTO.setReasoning(reasoning);
            decisionDTO.setIsHumanOverride(isHumanOverride != null ? isHumanOverride : false);

            // Save the decision
            DecisionDTO saved = decisionService.save(decisionDTO);

            // Link the decision to the issue
            IssueDTO issueUpdate = new IssueDTO();
            issueUpdate.setId(issueId);
            issueUpdate.setDecision(saved);
            issueUpdate.setUpdatedAt(Instant.now());
            issueService.partialUpdate(issueUpdate);

            log.debug("Created decision {} and linked to issue {}", saved.getId(), issueId);

            return objectMapper.writeValueAsString(saved);
        } catch (JsonProcessingException e) {
            log.error("Error processing decision creation: {}", e.getMessage());
            return "{\"error\":\"Invalid JSON format or processing error\",\"message\":\"" + e.getMessage() + "\"}";
        } catch (Exception e) {
            log.error("Error creating decision: {}", e.getMessage(), e);
            return "{\"error\":\"Failed to create decision\",\"message\":\"" + e.getMessage() + "\"}";
        }
    }

    @Tool(
        description = "Create a new payment decision with JSON for advanced use cases. " +
            "Required fields in JSON: decisionSource (AI|HUMAN), finalAction (RETRY_PAYMENT|MODIFY_PLAN|REFUND|CANCEL_PLAN|REJECT_DISPUTE|NO_ACTION). " +
            "Optional fields: originalAiRecommendation (AUTO_RESOLVE|HUMAN_REVIEW|ESCALATE), originalAiConfidence (0.0-1.0), reasoning (string), isHumanOverride (boolean). " +
            "Note: This method does NOT automatically link to an issue. Use createDecision with issueId parameter for that."
    )
    public String createDecisionAdvanced(@ToolParam(description = "JSON string with decision data") String decisionJson) {
        log.debug("MCP: Creating decision (advanced) with data: {}", decisionJson);
        try {
            // Parse the JSON into a DecisionDTO
            DecisionDTO decisionDTO = objectMapper.readValue(decisionJson, DecisionDTO.class);
            decisionDTO.setDecidedAt(Instant.now());

            // Validate required fields
            if (decisionDTO.getDecisionSource() == null) {
                return "{\"error\":\"Missing required field: decisionSource (must be AI or HUMAN)\"}";
            }
            if (decisionDTO.getFinalAction() == null) {
                return "{\"error\":\"Missing required field: finalAction\"}";
            }

            // Save the decision
            DecisionDTO saved = decisionService.save(decisionDTO);
            return objectMapper.writeValueAsString(saved);
        } catch (JsonProcessingException e) {
            log.error("Error processing decision creation: {}", e.getMessage());
            return "{\"error\":\"Invalid JSON format or processing error\",\"message\":\"" + e.getMessage() + "\"}";
        } catch (Exception e) {
            log.error("Error creating decision: {}", e.getMessage(), e);
            return "{\"error\":\"Failed to create decision\",\"message\":\"" + e.getMessage() + "\"}";
        }
    }

    @Tool(
        description = "Update an existing payment decision. Provide the decision ID and a JSON string with the fields to update. " +
            "Only provided fields will be updated (partial update). " +
            "Fields: decisionSource (AI|HUMAN), finalAction (RETRY_PAYMENT|MODIFY_PLAN|REFUND|CANCEL_PLAN|REJECT_DISPUTE|NO_ACTION), " +
            "originalAiRecommendation (AUTO_RESOLVE|HUMAN_REVIEW|ESCALATE), originalAiConfidence (0.0-1.0), reasoning (string), isHumanOverride (boolean)"
    )
    public String updateDecision(
        @ToolParam(description = "Decision ID") Long decisionId,
        @ToolParam(description = "JSON string with fields to update") String updateJson
    ) {
        log.debug("MCP: Updating decision {} with data: {}", decisionId, updateJson);
        try {
            // First verify the decision exists
            Optional<DecisionDTO> existingDecision = decisionService.findOne(decisionId);
            if (!existingDecision.isPresent()) {
                return "{\"error\":\"Decision not found\",\"decisionId\":" + decisionId + "}";
            }

            // Parse the update JSON into a DecisionDTO
            DecisionDTO updateData = objectMapper.readValue(updateJson, DecisionDTO.class);
            updateData.setId(decisionId);
            updateData.setDecidedAt(Instant.now());

            // Perform partial update
            Optional<DecisionDTO> updated = decisionService.partialUpdate(updateData);

            if (updated.isPresent()) {
                return objectMapper.writeValueAsString(updated.orElseThrow());
            } else {
                return "{\"error\":\"Failed to update decision\",\"decisionId\":" + decisionId + "}";
            }
        } catch (JsonProcessingException e) {
            log.error("Error processing decision update for ID {}: {}", decisionId, e.getMessage());
            return "{\"error\":\"Invalid JSON format or processing error\",\"message\":\"" + e.getMessage() + "\"}";
        } catch (Exception e) {
            log.error("Error updating decision {}: {}", decisionId, e.getMessage(), e);
            return "{\"error\":\"Failed to update decision\",\"message\":\"" + e.getMessage() + "\"}";
        }
    }

    @Tool(
        description = "Record a final decision action for a payment issue. This is a convenience method to quickly set the decision outcome. " +
            "Automatically sets decidedAt timestamp."
    )
    public String recordDecisionAction(
        @ToolParam(description = "Decision ID") Long decisionId,
        @ToolParam(
            description = "Final action: RETRY_PAYMENT, MODIFY_PLAN, REFUND, CANCEL_PLAN, REJECT_DISPUTE, or NO_ACTION"
        ) String finalAction,
        @ToolParam(description = "Decision source: AI or HUMAN") String decisionSource,
        @ToolParam(description = "Optional reasoning for the decision") String reasoning,
        @ToolParam(description = "Whether this is a human override of an AI recommendation") Boolean isHumanOverride
    ) {
        log.debug("MCP: Recording decision action for {} - action: {}, source: {}", decisionId, finalAction, decisionSource);
        try {
            // Verify the decision exists
            Optional<DecisionDTO> existingDecision = decisionService.findOne(decisionId);
            if (!existingDecision.isPresent()) {
                return "{\"error\":\"Decision not found\",\"decisionId\":" + decisionId + "}";
            }

            // Create partial update DTO
            DecisionDTO updateData = new DecisionDTO();
            updateData.setId(decisionId);
            updateData.setDecidedAt(Instant.now());

            // Parse and set enums
            try {
                updateData.setFinalAction(com.brevy.payments.domain.enumeration.TakenAction.valueOf(finalAction.toUpperCase()));
            } catch (IllegalArgumentException e) {
                return "{\"error\":\"Invalid finalAction value. Must be RETRY_PAYMENT, MODIFY_PLAN, REFUND, CANCEL_PLAN, REJECT_DISPUTE, or NO_ACTION\"}";
            }

            try {
                updateData.setDecisionSource(com.brevy.payments.domain.enumeration.DecisionSource.valueOf(decisionSource.toUpperCase()));
            } catch (IllegalArgumentException e) {
                return "{\"error\":\"Invalid decisionSource value. Must be AI or HUMAN\"}";
            }

            updateData.setReasoning(reasoning);
            updateData.setIsHumanOverride(isHumanOverride);

            // Perform partial update
            Optional<DecisionDTO> updated = decisionService.partialUpdate(updateData);

            if (updated.isPresent()) {
                return objectMapper.writeValueAsString(updated.orElseThrow());
            } else {
                return "{\"error\":\"Failed to update decision\",\"decisionId\":" + decisionId + "}";
            }
        } catch (JsonProcessingException e) {
            log.error("Error serializing updated decision {}: {}", decisionId, e.getMessage());
            return "{\"error\":\"Processing error\",\"message\":\"" + e.getMessage() + "\"}";
        } catch (Exception e) {
            log.error("Error recording decision action {}: {}", decisionId, e.getMessage(), e);
            return "{\"error\":\"Failed to update decision\",\"message\":\"" + e.getMessage() + "\"}";
        }
    }
}
