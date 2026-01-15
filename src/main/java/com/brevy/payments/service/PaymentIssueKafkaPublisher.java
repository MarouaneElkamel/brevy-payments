package com.brevy.payments.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.stream.function.StreamBridge;
import org.springframework.stereotype.Service;

/**
 * Service for publishing payment issue events to Kafka.
 */
@Service
public class PaymentIssueKafkaPublisher {

    private static final Logger LOG = LoggerFactory.getLogger(PaymentIssueKafkaPublisher.class);

    @Value("${application.kafka.payment-issues-topic:payment-issues}")
    private String paymentIssuesTopic;

    private final StreamBridge streamBridge;
    private final ObjectMapper objectMapper;

    public PaymentIssueKafkaPublisher(StreamBridge streamBridge, ObjectMapper objectMapper) {
        this.streamBridge = streamBridge;
        this.objectMapper = objectMapper;
    }

    /**
     * Publish a payment issue event to Kafka.
     *
     * @param issueId the ID of the issue to publish
     * @param eventType the type of event (ISSUE_CREATED or ISSUE_UPDATED)
     */
    public void publishIssueEvent(Long issueId, String eventType) {
        try {
            Map<String, Object> message = new HashMap<>();
            message.put("issueId", issueId);
            message.put("timestamp", Instant.now().toString());
            message.put("eventType", eventType);

            String jsonMessage = objectMapper.writeValueAsString(message);

            // Use the kafkaProducer-out-0 binding from application.yml
            streamBridge.send("kafkaProducer-out-0", jsonMessage);

            LOG.info("Published payment issue event to Kafka: issueId={}, eventType={}", issueId, eventType);
        } catch (Exception e) {
            LOG.error("Failed to publish payment issue event to Kafka: issueId={}, eventType={}", issueId, eventType, e);
            throw new RuntimeException("Failed to publish issue to Kafka", e);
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
