package com.brevy.payments.service;

import com.brevy.payments.domain.Decision;
import com.brevy.payments.domain.Issue;
import com.brevy.payments.domain.StatusHistory;
import com.brevy.payments.domain.enumeration.DecisionSource;
import com.brevy.payments.domain.enumeration.IssueStatus;
import com.brevy.payments.repository.DecisionRepository;
import com.brevy.payments.repository.IssueRepository;
import com.brevy.payments.repository.StatusHistoryRepository;
import com.brevy.payments.service.dto.HumanReviewDecisionDTO;
import com.brevy.payments.service.dto.ReviewFeedbackEventDTO;
import com.brevy.payments.web.rest.errors.BadRequestAlertException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service for handling human review decisions.
 */
@Service
@Transactional
public class HumanReviewService {

    private static final Logger LOG = LoggerFactory.getLogger(HumanReviewService.class);
    private static final String REVIEW_FEEDBACK_BINDING = "reviewFeedback-out-0";

    private final IssueRepository issueRepository;
    private final DecisionRepository decisionRepository;
    private final StatusHistoryRepository statusHistoryRepository;
    private final ResilientKafkaProducer resilientKafkaProducer;
    private final ObjectMapper objectMapper;

    public HumanReviewService(
        IssueRepository issueRepository,
        DecisionRepository decisionRepository,
        StatusHistoryRepository statusHistoryRepository,
        ResilientKafkaProducer resilientKafkaProducer,
        ObjectMapper objectMapper
    ) {
        this.issueRepository = issueRepository;
        this.decisionRepository = decisionRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.resilientKafkaProducer = resilientKafkaProducer;
        this.objectMapper = objectMapper;
    }

    /**
     * Submit a human review decision for an issue.
     *
     * @param issueId the ID of the issue being reviewed
     * @param reviewDecision the human's decision
     * @return the created Decision entity
     */
    public Decision submitReview(Long issueId, HumanReviewDecisionDTO reviewDecision) {
        LOG.debug("Processing human review for issue ID: {}", issueId);

        // Fetch the issue
        Issue issue = issueRepository
            .findById(issueId)
            .orElseThrow(() -> new BadRequestAlertException("Issue not found", "Issue", "idnotfound"));

        // Validate that issue is in a reviewable state
        if (issue.getStatus() != IssueStatus.HUMAN_REVIEW_REQUIRED) {
            throw new BadRequestAlertException("Issue is not in HUMAN_REVIEW_REQUIRED status", "Issue", "invalidstatus");
        }

        // Check if a decision already exists
        Decision decision;
        boolean isOverride = false;

        if (issue.getDecision() != null) {
            decision = issue.getDecision();

            // If there's already a human override, don't allow another one
            if (Boolean.TRUE.equals(decision.getIsHumanOverride())) {
                throw new BadRequestAlertException("Decision has already been reviewed by a human", "Decision", "alreadyreviewed");
            }

            // This is an override of an AI decision
            isOverride = true;
            LOG.debug("Overriding existing AI decision for issue ID: {}", issueId);
        } else {
            // Create new decision
            decision = new Decision();
            decision.setIssue(issue);
        }

        // Update/Set decision fields
        decision.setDecisionSource(DecisionSource.HUMAN);
        decision.setFinalAction(reviewDecision.getTakenAction());
        decision.setOriginalAiRecommendation(issue.getAiRecommendation());
        decision.setOriginalAiConfidence(issue.getAiConfidence());
        decision.setReasoning(reviewDecision.getReasoning());
        decision.setIsHumanOverride(true);
        decision.setDecidedAt(Instant.now());

        // Save the decision
        decision = decisionRepository.save(decision);

        // Update the issue status and create status history
        IssueStatus previousStatus = issue.getStatus();
        IssueStatus newStatus = IssueStatus.RESOLVED;

        issue.setStatus(newStatus);
        issue.setUpdatedAt(Instant.now());
        issue.setDecision(decision);
        issue = issueRepository.save(issue);

        // Create status history entry
        StatusHistory statusHistory = new StatusHistory();
        statusHistory.setPreviousStatus(previousStatus);
        statusHistory.setNewStatus(newStatus);
        statusHistory.setChangedAt(Instant.now());
        statusHistory.setTransitionNote(
            isOverride
                ? String.format(
                      "Human override: Changed from AI decision (%s) to %s. Reviewer reasoning: %s",
                      decision.getFinalAction(),
                      reviewDecision.getTakenAction(),
                      reviewDecision.getReasoning() != null ? reviewDecision.getReasoning() : "No reasoning provided"
                  )
                : String.format(
                      "Human review: Action taken: %s. Reviewer reasoning: %s",
                      reviewDecision.getTakenAction(),
                      reviewDecision.getReasoning() != null ? reviewDecision.getReasoning() : "No reasoning provided"
                  )
        );
        statusHistory.setIssue(issue);
        statusHistoryRepository.save(statusHistory);

        LOG.debug("Created status history entry for issue ID: {} - {} -> {}", issueId, previousStatus, newStatus);

        // Publish feedback to Kafka for AI learning
        publishReviewFeedback(issue, reviewDecision, decision);

        if (isOverride) {
            LOG.info(
                "Human override submitted for issue ID: {} - AI decision overridden with action: {}",
                issueId,
                reviewDecision.getTakenAction()
            );
        } else {
            LOG.info("Human review submitted for issue ID: {} with action: {}", issueId, reviewDecision.getTakenAction());
        }

        return decision;
    }

    /**
     * Publish review feedback to Kafka for the AI agent to learn from.
     * Uses exponential backoff retry for resilient delivery.
     *
     * @param issue the issue that was reviewed
     * @param reviewDecision the human's decision
     * @param decision the saved Decision entity
     */
    private void publishReviewFeedback(Issue issue, HumanReviewDecisionDTO reviewDecision, Decision decision) {
        try {
            ReviewFeedbackEventDTO feedback = new ReviewFeedbackEventDTO();
            feedback.setIssueId(issue.getId());
            feedback.setExternalId(issue.getExternalId());
            feedback.setIssueType(issue.getType());
            feedback.setPriority(issue.getPriority());
            feedback.setAmount(issue.getAmount());
            feedback.setDaysOverdue(issue.getDaysOverdue());
            feedback.setAiRecommendation(issue.getAiRecommendation());
            feedback.setAiConfidence(issue.getAiConfidence());
            feedback.setAiReasoning(issue.getAiReasoning());
            feedback.setHumanAction(reviewDecision.getTakenAction());
            feedback.setHumanReasoning(reviewDecision.getReasoning());
            feedback.setAgreedWithAi(reviewDecision.getAgreedWithAi());
            feedback.setModifiedAiRecommendation(reviewDecision.getModifiedAiRecommendation());
            feedback.setReviewedAt(decision.getDecidedAt());

            String feedbackJson = objectMapper.writeValueAsString(feedback);

            LOG.debug("Publishing review feedback to Kafka for issue ID: {}", issue.getId());

            // Use resilient producer with exponential backoff (best-effort)
            resilientKafkaProducer.sendWithRetryBestEffort(REVIEW_FEEDBACK_BINDING, feedbackJson, issue.getId());
        } catch (JsonProcessingException e) {
            LOG.error("Failed to serialize review feedback for issue ID: {}", issue.getId(), e);
            // Don't fail the request - feedback publishing is best-effort
        } catch (Exception e) {
            LOG.error("Failed to prepare review feedback for issue ID: {}", issue.getId(), e);
            // Don't fail the request - feedback publishing is best-effort
        }
    }
}
