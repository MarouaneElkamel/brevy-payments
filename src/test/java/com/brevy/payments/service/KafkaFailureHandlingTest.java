package com.brevy.payments.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.stream.function.StreamBridge;
import org.springframework.messaging.Message;
import org.springframework.retry.support.RetryTemplate;

/**
 * Tests specifically for failure handling scenarios in Kafka publishing.
 */
@ExtendWith(MockitoExtension.class)
class KafkaFailureHandlingTest {

    @Mock
    private StreamBridge streamBridge;

    private RetryTemplate retryTemplate;
    private SimpleMeterRegistry meterRegistry;
    private ResilientKafkaProducer resilientKafkaProducer;

    @BeforeEach
    void setUp() {
        // Configure retry template with SHORTER intervals for testing (to avoid timeouts)
        retryTemplate = new RetryTemplate();
        org.springframework.retry.backoff.ExponentialBackOffPolicy backOffPolicy =
            new org.springframework.retry.backoff.ExponentialBackOffPolicy();
        backOffPolicy.setInitialInterval(100); // 100ms for fast tests
        backOffPolicy.setMultiplier(2.0); // double each time
        backOffPolicy.setMaxInterval(1000); // cap at 1 second

        org.springframework.retry.policy.SimpleRetryPolicy retryPolicy = new org.springframework.retry.policy.SimpleRetryPolicy();
        retryPolicy.setMaxAttempts(5); // total 5 attempts (1 initial + 4 retries)

        retryTemplate.setBackOffPolicy(backOffPolicy);
        retryTemplate.setRetryPolicy(retryPolicy);

        meterRegistry = new SimpleMeterRegistry();
        resilientKafkaProducer = new ResilientKafkaProducer(streamBridge, retryTemplate, meterRegistry);
    }

    @Test
    void testKafkaConnectionTimeout() {
        // Given - simulate connection timeout
        when(streamBridge.send(anyString(), any(Message.class))).thenThrow(new RuntimeException("Connection timed out after 30000ms"));

        // When/Then
        assertThatThrownBy(() -> resilientKafkaProducer.sendWithRetry("test-binding", "test-message"))
            .isInstanceOf(ResilientKafkaProducer.KafkaPublishException.class)
            .hasMessageContaining("Failed to publish message to Kafka after retries")
            .hasCauseInstanceOf(RuntimeException.class);

        // Verify all 5 attempts were made before giving up
        verify(streamBridge, times(5)).send(anyString(), any(Message.class));
        assertThat(meterRegistry.counter("kafka.producer.failure").count()).isEqualTo(1.0);
    }

    @Test
    void testKafkaBrokerUnavailable() {
        // Given - simulate broker unavailable
        when(streamBridge.send(anyString(), any(Message.class))).thenThrow(
            new RuntimeException("No resolvable bootstrap urls given in bootstrap.servers")
        );

        // When/Then
        assertThatThrownBy(() -> resilientKafkaProducer.sendWithRetry("test-binding", "test-message")).isInstanceOf(
            ResilientKafkaProducer.KafkaPublishException.class
        );

        verify(streamBridge, times(5)).send(anyString(), any(Message.class));
    }

    @Test
    void testKafkaTopicNotFound() {
        // Given - simulate topic doesn't exist
        when(streamBridge.send(anyString(), any(Message.class))).thenThrow(new RuntimeException("Topic 'payment-issues' not found"));

        // When/Then
        assertThatThrownBy(() -> resilientKafkaProducer.sendWithRetry("test-binding", "test-message"))
            .isInstanceOf(ResilientKafkaProducer.KafkaPublishException.class)
            .hasStackTraceContaining("Topic 'payment-issues' not found");

        verify(streamBridge, times(5)).send(anyString(), any(Message.class));
    }

    @Test
    void testIntermittentFailures() {
        // Given - fail on attempts 1, 3, 5, succeed on 2, 4
        AtomicInteger attemptCount = new AtomicInteger(0);
        when(streamBridge.send(anyString(), any(Message.class))).thenAnswer(invocation -> {
            int attempt = attemptCount.incrementAndGet();
            if (attempt % 2 == 1) {
                // Odd attempts fail
                return false;
            } else {
                // Even attempts succeed
                return true;
            }
        });

        // When - should succeed on attempt 2
        boolean result = resilientKafkaProducer.sendWithRetry("test-binding", "test-message");

        // Then
        assertThat(result).isTrue();
        assertThat(attemptCount.get()).isEqualTo(2);
        assertThat(meterRegistry.counter("kafka.producer.success").count()).isEqualTo(1.0);
        assertThat(meterRegistry.counter("kafka.producer.retry").count()).isEqualTo(1.0);
    }

    @Test
    void testNullPointerException() {
        // Given - simulate NPE (invalid state)
        when(streamBridge.send(anyString(), any(Message.class))).thenThrow(new NullPointerException("StreamBridge not initialized"));

        // When/Then
        assertThatThrownBy(() -> resilientKafkaProducer.sendWithRetry("test-binding", "test-message"))
            .isInstanceOf(ResilientKafkaProducer.KafkaPublishException.class)
            .hasMessageContaining("Failed to publish message to Kafka after retries");

        verify(streamBridge, times(5)).send(anyString(), any(Message.class));
    }

    @Test
    void testRecoveryAfterMultipleFailures() {
        // Given - fail 4 times, succeed on 5th (last attempt)
        when(streamBridge.send(anyString(), any(Message.class)))
            .thenReturn(false)
            .thenReturn(false)
            .thenReturn(false)
            .thenReturn(false)
            .thenReturn(true);

        // When
        boolean result = resilientKafkaProducer.sendWithRetry("test-binding", "test-message");

        // Then
        assertThat(result).isTrue();
        verify(streamBridge, times(5)).send(anyString(), any(Message.class));
        assertThat(meterRegistry.counter("kafka.producer.success").count()).isEqualTo(1.0);
        assertThat(meterRegistry.counter("kafka.producer.retry").count()).isEqualTo(4.0);
    }

    @Test
    void testFailureJustBeforeSuccess() {
        // Given - fail on last retry before max attempts
        when(streamBridge.send(anyString(), any(Message.class)))
            .thenReturn(false)
            .thenReturn(false)
            .thenReturn(false)
            .thenReturn(false)
            .thenReturn(false); // All 5 attempts fail

        // When/Then
        assertThatThrownBy(() -> resilientKafkaProducer.sendWithRetry("test-binding", "test-message")).isInstanceOf(
            ResilientKafkaProducer.KafkaPublishException.class
        );

        verify(streamBridge, times(5)).send(anyString(), any(Message.class));
        assertThat(meterRegistry.counter("kafka.producer.failure").count()).isEqualTo(1.0);
    }

    @Test
    void testDifferentExceptionTypes() {
        // Test that different exception types are all handled and retried

        // Test RuntimeException
        when(streamBridge.send(anyString(), any(Message.class))).thenThrow(new RuntimeException("Test exception"));
        assertThatThrownBy(() -> resilientKafkaProducer.sendWithRetry("test-binding", "test-message"))
            .isInstanceOf(ResilientKafkaProducer.KafkaPublishException.class)
            .hasMessageContaining("Failed to publish message to Kafka after retries");

        // Test IllegalStateException
        clearInvocations(streamBridge);
        when(streamBridge.send(anyString(), any(Message.class))).thenThrow(new IllegalStateException("Test exception"));
        assertThatThrownBy(() -> resilientKafkaProducer.sendWithRetry("test-binding", "test-message"))
            .isInstanceOf(ResilientKafkaProducer.KafkaPublishException.class)
            .hasMessageContaining("Failed to publish message to Kafka after retries");

        // Test IllegalArgumentException
        clearInvocations(streamBridge);
        when(streamBridge.send(anyString(), any(Message.class))).thenThrow(new IllegalArgumentException("Test exception"));
        assertThatThrownBy(() -> resilientKafkaProducer.sendWithRetry("test-binding", "test-message"))
            .isInstanceOf(ResilientKafkaProducer.KafkaPublishException.class)
            .hasMessageContaining("Failed to publish message to Kafka after retries");

        // Verify last invocation count (should be 5 attempts for the last call)
        verify(streamBridge, times(5)).send(anyString(), any(Message.class));

        // Verify retry counter was incremented across all tests
        assertThat(meterRegistry.counter("kafka.producer.retry").count()).isGreaterThan(10.0); // At least 4 retries per test × 3 tests
    }

    @Test
    void testBestEffortNeverThrows() {
        // Given - various failure scenarios
        when(streamBridge.send(anyString(), any(Message.class)))
            .thenThrow(new RuntimeException("Connection failed"))
            .thenThrow(new IllegalStateException("Invalid state"))
            .thenReturn(false);

        // When - should never throw
        assertThatCode(() -> {
            resilientKafkaProducer.sendWithRetryBestEffort("binding1", "message1", 1L);
            resilientKafkaProducer.sendWithRetryBestEffort("binding2", "message2", 2L);
            resilientKafkaProducer.sendWithRetryBestEffort("binding3", "message3", 3L);
        }).doesNotThrowAnyException();

        // Then - verify failures were logged but not thrown
        verify(streamBridge, times(15)).send(anyString(), any(Message.class)); // 5 attempts for each of 3 messages
    }

    @Test
    void testRetryCounterIncrementsCorrectly() {
        // Given - fail 3 times, then succeed
        when(streamBridge.send(anyString(), any(Message.class))).thenReturn(false).thenReturn(false).thenReturn(false).thenReturn(true);

        // When
        resilientKafkaProducer.sendWithRetry("test-binding", "test-message");

        // Then - should have exactly 3 retries (attempts 2, 3, 4)
        assertThat(meterRegistry.counter("kafka.producer.retry").count()).isEqualTo(3.0);
        assertThat(meterRegistry.counter("kafka.producer.success").count()).isEqualTo(1.0);
    }

    @Test
    void testMessageBodyPreservedThroughRetries() {
        // Given
        AtomicInteger attemptCount = new AtomicInteger(0);
        String expectedMessage = "test-message-123";

        when(streamBridge.send(anyString(), any(Message.class))).thenAnswer(invocation -> {
            Message<?> message = invocation.getArgument(1);
            assertThat(message.getPayload()).isEqualTo(expectedMessage);
            return attemptCount.incrementAndGet() > 2; // Succeed on 3rd attempt
        });

        // When
        resilientKafkaProducer.sendWithRetry("test-binding", expectedMessage);

        // Then
        assertThat(attemptCount.get()).isEqualTo(3);
        verify(streamBridge, times(3)).send(anyString(), any(Message.class));
    }

    @Test
    void testBindingNamePreservedThroughRetries() {
        // Given
        AtomicInteger attemptCount = new AtomicInteger(0);
        String expectedBinding = "specific-binding-name";

        when(streamBridge.send(anyString(), any(Message.class))).thenAnswer(invocation -> {
            String binding = invocation.getArgument(0);
            assertThat(binding).isEqualTo(expectedBinding);
            return attemptCount.incrementAndGet() > 2;
        });

        // When
        resilientKafkaProducer.sendWithRetry(expectedBinding, "test-message");

        // Then
        verify(streamBridge, times(3)).send(eq(expectedBinding), any(Message.class));
    }
}
