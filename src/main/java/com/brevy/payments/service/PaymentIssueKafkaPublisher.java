package com.brevy.payments.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Service for publishing payment issue events to Kafka with retry and backoff.
 */
@Service
public class PaymentIssueKafkaPublisher {

    private static final Logger LOG = LoggerFactory.getLogger(PaymentIssueKafkaPublisher.class);
    private static final String KAFKA_BINDING = "kafkaProducer-out-0";

    @Value("${application.kafka.payment-issues-topic:payment-issues}")
    private String paymentIssuesTopic;

    private final ResilientKafkaProducer resilientKafkaProducer;
    private final ObjectMapper objectMapper;

    public PaymentIssueKafkaPublisher(ResilientKafkaProducer resilientKafkaProducer, ObjectMapper objectMapper) {
        this.resilientKafkaProducer = resilientKafkaProducer;
        this.objectMapper = objectMapper;
    }

    /**
     * Publish a payment issue event to Kafka with exponential backoff retry.
     *
     * @param issueId the ID of the issue to publish
     * @param eventType the type of event (ISSUE_CREATED or ISSUE_UPDATED)
     * @throws ResilientKafkaProducer.KafkaPublishException if publishing fails after all retries
     */
    public void publishIssueEvent(Long issueId, String eventType) {
        try {
            Map<String, Object> message = new HashMap<>();
            message.put("issueId", issueId);
            message.put("timestamp", Instant.now().toString());
            message.put("eventType", eventType);

            String jsonMessage = objectMapper.writeValueAsString(message);

            LOG.debug("Publishing payment issue event to Kafka: issueId={}, eventType={}", issueId, eventType);

            // Use resilient producer with exponential backoff
            resilientKafkaProducer.sendWithRetry(KAFKA_BINDING, jsonMessage);

            LOG.info("Successfully published payment issue event to Kafka: issueId={}, eventType={}", issueId, eventType);
        } catch (ResilientKafkaProducer.KafkaPublishException e) {
            LOG.error("Failed to publish payment issue event to Kafka after retries: issueId={}, eventType={}", issueId, eventType, e);
            throw new RuntimeException("Failed to publish issue to Kafka after retries", e);
        } catch (Exception e) {
            LOG.error("Error preparing payment issue event: issueId={}, eventType={}", issueId, eventType, e);
            throw new RuntimeException("Failed to prepare issue message for Kafka", e);
        }
    }

    /**
     * Publish an ISSUE_CREATED event.
     *
     * @param issueId the ID of the newly created issue
     */
    public void publishIssueCreated(Long issueId) {
        publishIssueEvent(issueId, "ISSUE_CREATED");
    }

    /**
     * Publish an ISSUE_UPDATED event.
     *
     * @param issueId the ID of the updated issue
     */
    public void publishIssueUpdated(Long issueId) {
        publishIssueEvent(issueId, "ISSUE_UPDATED");
    }
}
