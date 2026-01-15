package com.brevy.payments.mcp;

import com.brevy.payments.service.IssueQueryService;
import com.brevy.payments.service.IssueService;
import com.brevy.payments.service.StatusHistoryService;
import com.brevy.payments.service.criteria.IssueCriteria;
import com.brevy.payments.service.dto.IssueDTO;
import com.brevy.payments.service.dto.StatusHistoryDTO;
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
 * MCP Tools for Issue operations.
 */
@Component
public class IssueMcpTools {

    private static final Logger log = LoggerFactory.getLogger(IssueMcpTools.class);
    private final IssueService issueService;
    private final IssueQueryService issueQueryService;
    private final StatusHistoryService statusHistoryService;
    private final ObjectMapper objectMapper;

    public IssueMcpTools(
        IssueService issueService,
        IssueQueryService issueQueryService,
        StatusHistoryService statusHistoryService,
        ObjectMapper objectMapper
    ) {
        this.issueService = issueService;
        this.issueQueryService = issueQueryService;
        this.statusHistoryService = statusHistoryService;
        this.objectMapper = objectMapper;
    }

    /**
     * Helper method to create a status history entry when an issue status changes.
     */
    private void createStatusHistory(IssueDTO issue, com.brevy.payments.domain.enumeration.IssueStatus previousStatus, String note) {
        try {
            StatusHistoryDTO history = new StatusHistoryDTO();
            history.setIssue(issue);
            history.setPreviousStatus(previousStatus);
            history.setNewStatus(issue.getStatus());
            history.setChangedAt(Instant.now());
            history.setTransitionNote(note != null ? note : "Status updated via MCP");

            statusHistoryService.save(history);
            log.debug("Created status history for issue {}: {} -> {}", issue.getId(), previousStatus, issue.getStatus());
        } catch (Exception e) {
            log.error("Failed to create status history for issue {}: {}", issue.getId(), e.getMessage(), e);
            // Don't fail the operation if history creation fails
        }
    }

    @Tool(
        description = "Get issue by ID with full details including status, priority, AI recommendations, and associated customer/transaction"
    )
    public String getIssueById(@ToolParam(description = "Issue ID") Long issueId) {
        log.debug("MCP: Getting issue by ID: {}", issueId);
        try {
            Optional<IssueDTO> issue = issueService.findOne(issueId);
            return issue.isPresent() ? objectMapper.writeValueAsString(issue.orElseThrow()) : "{\"error\":\"Issue not found\"}";
        } catch (JsonProcessingException e) {
            log.error("Error serializing issue", e);
            return "{\"error\":\"Processing error\"}";
        }
    }

    @Tool(description = "List issues with pagination")
    public String listIssues(
        @ToolParam(description = "Page number (0-based)") Integer page,
        @ToolParam(description = "Page size") Integer size
    ) {
        log.debug("MCP: Listing issues - page: {}, size: {}", page, size);
        try {
            int p = page != null ? page : 0;
            int s = size != null ? Math.min(size, 100) : 20;
            Page<IssueDTO> issues = issueQueryService.findByCriteria(new IssueCriteria(), PageRequest.of(p, s));
            return objectMapper.writeValueAsString(issues);
        } catch (JsonProcessingException e) {
            log.error("Error serializing issues", e);
            return "{\"error\":\"Processing error\"}";
        }
    }

    @Tool(
        description = "Update an existing issue. Provide the issue ID and a JSON string with the fields to update. Only provided fields will be updated (partial update). " +
            "Fields: status (PENDING|PROCESSING|AUTO_RESOLVED|HUMAN_REVIEW_REQUIRED|ESCALATED|RESOLVED), " +
            "priority (LOW|MEDIUM|HIGH|CRITICAL), " +
            "aiRecommendation (AUTO_RESOLVE|HUMAN_REVIEW|ESCALATE), " +
            "aiConfidence (0.0-1.0), " +
            "aiReasoning (string), " +
            "autoRetryCount (integer), " +
            "reason (string)"
    )
    public String updateIssue(
        @ToolParam(description = "Issue ID") Long issueId,
        @ToolParam(description = "JSON string with fields to update") String updateJson
    ) {
        log.debug("MCP: Updating issue {} with data: {}", issueId, updateJson);
        try {
            // First verify the issue exists
            Optional<IssueDTO> existingIssue = issueService.findOne(issueId);
            if (!existingIssue.isPresent()) {
                return "{\"error\":\"Issue not found\",\"issueId\":" + issueId + "}";
            }

            // Parse the update JSON into an IssueDTO
            IssueDTO updateData = objectMapper.readValue(updateJson, IssueDTO.class);
            updateData.setId(issueId);
            updateData.setUpdatedAt(Instant.now());

            // Perform partial update
            Optional<IssueDTO> updated = issueService.partialUpdate(updateData);

            if (updated.isPresent()) {
                return objectMapper.writeValueAsString(updated.orElseThrow());
            } else {
                return "{\"error\":\"Failed to update issue\",\"issueId\":" + issueId + "}";
            }
        } catch (JsonProcessingException e) {
            log.error("Error processing issue update for ID {}: {}", issueId, e.getMessage());
            return "{\"error\":\"Invalid JSON format or processing error\",\"message\":\"" + e.getMessage() + "\"}";
        } catch (Exception e) {
            log.error("Error updating issue {}: {}", issueId, e.getMessage(), e);
            return "{\"error\":\"Failed to update issue\",\"message\":\"" + e.getMessage() + "\"}";
        }
    }

    @Tool(
        description = "Update AI recommendation fields for an issue. This is a convenience method to update just the AI-related fields. " +
            "Automatically sets updatedAt timestamp."
    )
    public String updateIssueAiRecommendation(
        @ToolParam(description = "Issue ID") Long issueId,
        @ToolParam(description = "AI recommendation: AUTO_RESOLVE, HUMAN_REVIEW, or ESCALATE") String aiRecommendation,
        @ToolParam(description = "AI confidence level (0.0 to 1.0)") Double aiConfidence,
        @ToolParam(description = "AI reasoning explanation") String aiReasoning
    ) {
        log.debug("MCP: Updating AI recommendation for issue {}: {} (confidence: {})", issueId, aiRecommendation, aiConfidence);
        try {
            // Verify the issue exists
            Optional<IssueDTO> existingIssue = issueService.findOne(issueId);
            if (!existingIssue.isPresent()) {
                return "{\"error\":\"Issue not found\",\"issueId\":" + issueId + "}";
            }

            // Create partial update DTO
            IssueDTO updateData = new IssueDTO();
            updateData.setId(issueId);
            updateData.setUpdatedAt(Instant.now());

            // Parse and set AI recommendation enum
            if (aiRecommendation != null) {
                try {
                    updateData.setAiRecommendation(
                        com.brevy.payments.domain.enumeration.RecommendationAction.valueOf(aiRecommendation.toUpperCase())
                    );
                } catch (IllegalArgumentException e) {
                    return "{\"error\":\"Invalid AI recommendation value. Must be AUTO_RESOLVE, HUMAN_REVIEW, or ESCALATE\"}";
                }
            }

            updateData.setAiConfidence(aiConfidence);
            updateData.setAiReasoning(aiReasoning);

            // Perform partial update
            Optional<IssueDTO> updated = issueService.partialUpdate(updateData);

            if (updated.isPresent()) {
                return objectMapper.writeValueAsString(updated.orElseThrow());
            } else {
                return "{\"error\":\"Failed to update issue\",\"issueId\":" + issueId + "}";
            }
        } catch (JsonProcessingException e) {
            log.error("Error serializing updated issue {}: {}", issueId, e.getMessage());
            return "{\"error\":\"Processing error\",\"message\":\"" + e.getMessage() + "\"}";
        } catch (Exception e) {
            log.error("Error updating issue AI recommendation {}: {}", issueId, e.getMessage(), e);
            return "{\"error\":\"Failed to update issue\",\"message\":\"" + e.getMessage() + "\"}";
        }
    }

    @Tool(description = "Update issue status. Automatically sets updatedAt timestamp and creates status history log.")
    public String updateIssueStatus(
        @ToolParam(description = "Issue ID") Long issueId,
        @ToolParam(
            description = "New status: PENDING, PROCESSING, AUTO_RESOLVED, HUMAN_REVIEW_REQUIRED, ESCALATED, or RESOLVED"
        ) String status,
        @ToolParam(description = "Optional note about the status change") String statusNote
    ) {
        log.debug("MCP: Updating status for issue {} to: {}", issueId, status);
        try {
            // Verify the issue exists and get previous status
            Optional<IssueDTO> existingIssue = issueService.findOne(issueId);
            if (!existingIssue.isPresent()) {
                return "{\"error\":\"Issue not found\",\"issueId\":" + issueId + "}";
            }

            com.brevy.payments.domain.enumeration.IssueStatus previousStatus = existingIssue.orElseThrow().getStatus();

            // Create partial update DTO
            IssueDTO updateData = new IssueDTO();
            updateData.setId(issueId);
            updateData.setUpdatedAt(Instant.now());

            // Parse and set status enum
            com.brevy.payments.domain.enumeration.IssueStatus newStatus;
            try {
                newStatus = com.brevy.payments.domain.enumeration.IssueStatus.valueOf(status.toUpperCase());
                updateData.setStatus(newStatus);
            } catch (IllegalArgumentException e) {
                return "{\"error\":\"Invalid status value. Must be PENDING, PROCESSING, AUTO_RESOLVED, HUMAN_REVIEW_REQUIRED, ESCALATED, or RESOLVED\"}";
            }

            // Perform partial update
            Optional<IssueDTO> updated = issueService.partialUpdate(updateData);

            if (updated.isPresent()) {
                // Create status history if status actually changed
                if (previousStatus != newStatus) {
                    createStatusHistory(updated.orElseThrow(), previousStatus, statusNote);
                }
                return objectMapper.writeValueAsString(updated.orElseThrow());
            } else {
                return "{\"error\":\"Failed to update issue\",\"issueId\":" + issueId + "}";
            }
        } catch (JsonProcessingException e) {
            log.error("Error serializing updated issue {}: {}", issueId, e.getMessage());
            return "{\"error\":\"Processing error\",\"message\":\"" + e.getMessage() + "\"}";
        } catch (Exception e) {
            log.error("Error updating issue status {}: {}", issueId, e.getMessage(), e);
            return "{\"error\":\"Failed to update issue\",\"message\":\"" + e.getMessage() + "\"}";
        }
    }

    @Tool(
        description = "Resolve an issue by marking it as RESOLVED. This is a convenience method that sets the status to RESOLVED, automatically updates the timestamp, and creates a status history log."
    )
    public String resolveIssue(
        @ToolParam(description = "Issue ID to resolve") Long issueId,
        @ToolParam(description = "Optional reason for resolution") String resolutionReason
    ) {
        log.debug("MCP: Resolving issue {} with reason: {}", issueId, resolutionReason);
        try {
            // Verify the issue exists and get previous status
            Optional<IssueDTO> existingIssue = issueService.findOne(issueId);
            if (!existingIssue.isPresent()) {
                return "{\"error\":\"Issue not found\",\"issueId\":" + issueId + "}";
            }

            com.brevy.payments.domain.enumeration.IssueStatus previousStatus = existingIssue.orElseThrow().getStatus();

            // Create partial update DTO
            IssueDTO updateData = new IssueDTO();
            updateData.setId(issueId);
            updateData.setStatus(com.brevy.payments.domain.enumeration.IssueStatus.RESOLVED);
            updateData.setUpdatedAt(Instant.now());

            // Add resolution reason if provided
            if (resolutionReason != null && !resolutionReason.trim().isEmpty()) {
                updateData.setReason(resolutionReason);
            }

            // Perform partial update
            Optional<IssueDTO> updated = issueService.partialUpdate(updateData);

            if (updated.isPresent()) {
                // Create status history if status actually changed
                if (previousStatus != com.brevy.payments.domain.enumeration.IssueStatus.RESOLVED) {
                    String historyNote =
                        "Issue resolved via MCP" +
                        (resolutionReason != null && !resolutionReason.trim().isEmpty() ? ": " + resolutionReason : "");
                    createStatusHistory(updated.orElseThrow(), previousStatus, historyNote);
                }
                return objectMapper.writeValueAsString(updated.orElseThrow());
            } else {
                return "{\"error\":\"Failed to resolve issue\",\"issueId\":" + issueId + "}";
            }
        } catch (JsonProcessingException e) {
            log.error("Error serializing resolved issue {}: {}", issueId, e.getMessage());
            return "{\"error\":\"Processing error\",\"message\":\"" + e.getMessage() + "\"}";
        } catch (Exception e) {
            log.error("Error resolving issue {}: {}", issueId, e.getMessage(), e);
            return "{\"error\":\"Failed to resolve issue\",\"message\":\"" + e.getMessage() + "\"}";
        }
    }
}
