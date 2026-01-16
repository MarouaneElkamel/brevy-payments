package com.brevy.payments.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.stream.function.StreamBridge;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.retry.RetryCallback;
import org.springframework.retry.RetryContext;
import org.springframework.retry.RetryListener;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Service;

/**
 * Service for sending messages to Kafka with exponential backoff retry logic.
 * This service wraps StreamBridge and provides resilient message publishing with:
 * - Exponential backoff retry
 * - Detailed logging of retry attempts
 * - Metrics for monitoring
 */
@Service
public class ResilientKafkaProducer {

    private static final Logger LOG = LoggerFactory.getLogger(ResilientKafkaProducer.class);

    private final StreamBridge streamBridge;
    private final RetryTemplate kafkaRetryTemplate;
    private final Counter successCounter;
    private final Counter failureCounter;
    private final Counter retryCounter;
    private final Timer sendTimer;

    public ResilientKafkaProducer(StreamBridge streamBridge, RetryTemplate kafkaRetryTemplate, MeterRegistry meterRegistry) {
        this.streamBridge = streamBridge;
        this.kafkaRetryTemplate = kafkaRetryTemplate;

        // Initialize metrics
        this.successCounter = Counter.builder("kafka.producer.success")
            .description("Number of successful Kafka message sends")
            .register(meterRegistry);

        this.failureCounter = Counter.builder("kafka.producer.failure")
            .description("Number of failed Kafka message sends after all retries")
            .register(meterRegistry);

        this.retryCounter = Counter.builder("kafka.producer.retry")
            .description("Number of Kafka send retry attempts")
            .register(meterRegistry);

        this.sendTimer = Timer.builder("kafka.producer.send.duration")
            .description("Time taken to send Kafka messages (including retries)")
            .register(meterRegistry);

        // Configure retry listener for logging
        kafkaRetryTemplate.registerListener(
            new RetryListener() {
                @Override
                public <T, E extends Throwable> void onError(RetryContext context, RetryCallback<T, E> callback, Throwable throwable) {
                    int retryCount = context.getRetryCount();
                    if (retryCount > 0) {
                        retryCounter.increment();
                        LOG.warn("Kafka send attempt {} failed. Will retry. Error: {}", retryCount, throwable.getMessage());
                    }
                }
            }
        );
    }

    /**
     * Send a message to Kafka with exponential backoff retry.
     *
     * @param binding the Spring Cloud Stream binding name (e.g., "kafkaProducer-out-0")
     * @param message the message to send
     * @return true if the message was sent successfully, false otherwise
     * @throws KafkaPublishException if all retry attempts fail
     */
    public boolean sendWithRetry(String binding, String message) {
        return sendTimer.record(() -> {
            try {
                boolean result = kafkaRetryTemplate.execute(context -> {
                    int attemptNumber = context.getRetryCount() + 1;

                    try {
                        LOG.debug("Attempting to send message to Kafka binding '{}' (attempt {})", binding, attemptNumber);

                        boolean sent = streamBridge.send(binding, MessageBuilder.withPayload(message).build());

                        if (!sent) {
                            throw new KafkaPublishException("StreamBridge.send() returned false - message was not accepted");
                        }

                        LOG.debug("Successfully sent message to Kafka binding '{}' on attempt {}", binding, attemptNumber);

                        return true;
                    } catch (Exception e) {
                        LOG.error("Failed to send message to Kafka binding '{}' on attempt {}", binding, attemptNumber, e);
                        throw new KafkaPublishException("Failed to publish message to Kafka: " + e.getMessage(), e);
                    }
                });

                successCounter.increment();
                return result;
            } catch (Exception e) {
                failureCounter.increment();
                LOG.error("Failed to send message to Kafka binding '{}' after all retry attempts", binding, e);
                throw new KafkaPublishException("Failed to publish message to Kafka after retries: " + e.getMessage(), e);
            }
        });
    }

    /**
     * Send a message to Kafka with exponential backoff retry.
     * This is a convenience method that returns void and logs failures instead of throwing.
     *
     * @param binding the Spring Cloud Stream binding name
     * @param message the message to send
     * @param issueId optional issue ID for logging context
     */
    public void sendWithRetryBestEffort(String binding, String message, Long issueId) {
        try {
            sendWithRetry(binding, message);
            LOG.info("Successfully published message to Kafka for issue ID: {}", issueId);
        } catch (KafkaPublishException e) {
            LOG.error(
                "Failed to publish message to Kafka for issue ID: {} after all retries. " + "Message will not be delivered.",
                issueId,
                e
            );
            // Don't throw - best effort delivery
        }
    }

    /**
     * Exception thrown when Kafka publishing fails.
     */
    public static class KafkaPublishException extends RuntimeException {

        public KafkaPublishException(String message) {
            super(message);
        }

        public KafkaPublishException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
