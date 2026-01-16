package com.brevy.payments.service;

import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.stream.function.StreamBridge;
import org.springframework.messaging.Message;
import org.springframework.retry.support.RetryTemplate;

/**
 * Integration tests for Kafka retry logic focusing on timing and concurrency.
 */
@ExtendWith(MockitoExtension.class)
class KafkaRetryIntegrationTest {

    @Mock
    private StreamBridge streamBridge;

    private SimpleMeterRegistry meterRegistry;
    private RetryTemplate retryTemplate;
    private ResilientKafkaProducer resilientKafkaProducer;

    private List<Long> retryTimestamps;

    @BeforeEach
    void setUp() {
        retryTimestamps = new ArrayList<>();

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
    void testExponentialBackoffTiming() {
        // Given - fail first 3 times, then succeed
        when(streamBridge.send(anyString(), any(Message.class))).thenAnswer(invocation -> {
            retryTimestamps.add(System.currentTimeMillis());
            return retryTimestamps.size() < 4 ? false : true; // Succeed on 4th attempt
        });

        // When
        long startTime = System.currentTimeMillis();
        boolean result = resilientKafkaProducer.sendWithRetry("test-binding", "test-message");

        // Then
        assertThat(result).isTrue();
        assertThat(retryTimestamps).hasSize(4);

        // Verify exponential backoff delays (with testing intervals: 100ms, 200ms, 400ms)
        // Delay 1->2: ~100ms
        long delay1 = retryTimestamps.get(1) - retryTimestamps.get(0);
        assertThat(delay1).isBetween(90L, 200L);

        // Delay 2->3: ~200ms
        long delay2 = retryTimestamps.get(2) - retryTimestamps.get(1);
        assertThat(delay2).isBetween(180L, 300L);

        // Delay 3->4: ~400ms
        long delay3 = retryTimestamps.get(3) - retryTimestamps.get(2);
        assertThat(delay3).isBetween(380L, 500L);

        // Total time should be approximately 100 + 200 + 400 = 700ms
        long totalTime = System.currentTimeMillis() - startTime;
        assertThat(totalTime).isBetween(650L, 1000L);
    }

    @Test
    void testRetryExhaustion() {
        // Given - always fail
        when(streamBridge.send(anyString(), any(Message.class))).thenReturn(false);

        // When/Then
        assertThatThrownBy(() -> resilientKafkaProducer.sendWithRetry("test-binding", "test-message"))
            .isInstanceOf(ResilientKafkaProducer.KafkaPublishException.class)
            .hasMessageContaining("Failed to publish message to Kafka after retries");

        // Verify retry was attempted 5 times (max attempts)
        verify(streamBridge, times(5)).send(anyString(), any(Message.class));

        // Verify failure metric was incremented
        await()
            .atMost(1, TimeUnit.SECONDS)
            .untilAsserted(() -> assertThat(meterRegistry.counter("kafka.producer.failure").count()).isGreaterThan(0));
    }

    @Test
    void testTransientFailureRecovery() {
        // Given - fail twice, then succeed (simulating transient network issue)
        when(streamBridge.send(anyString(), any(Message.class))).thenReturn(false, false, true);

        // When
        boolean result = resilientKafkaProducer.sendWithRetry("test-binding", "test-message");

        // Then
        assertThat(result).isTrue();
        verify(streamBridge, times(3)).send(anyString(), any(Message.class));

        // Verify metrics
        assertThat(meterRegistry.counter("kafka.producer.success").count()).isEqualTo(1.0);
        assertThat(meterRegistry.counter("kafka.producer.retry").count()).isEqualTo(2.0);
        assertThat(meterRegistry.counter("kafka.producer.failure").count()).isEqualTo(0.0);
    }

    @Test
    void testExceptionDuringPublish() {
        // Given - throw exception on first attempt, succeed on second
        when(streamBridge.send(anyString(), any(Message.class))).thenThrow(new RuntimeException("Connection timeout")).thenReturn(true);

        // When
        boolean result = resilientKafkaProducer.sendWithRetry("test-binding", "test-message");

        // Then
        assertThat(result).isTrue();
        verify(streamBridge, times(2)).send(anyString(), any(Message.class));

        // Verify retry metric was incremented
        assertThat(meterRegistry.counter("kafka.producer.retry").count()).isEqualTo(1.0);
    }

    @Test
    void testMultipleConsecutiveFailures() {
        // Given - always throw exception
        when(streamBridge.send(anyString(), any(Message.class))).thenThrow(new RuntimeException("Kafka broker unavailable"));

        // When/Then
        assertThatThrownBy(() -> resilientKafkaProducer.sendWithRetry("test-binding", "test-message"))
            .isInstanceOf(ResilientKafkaProducer.KafkaPublishException.class)
            .hasCauseInstanceOf(RuntimeException.class)
            .hasStackTraceContaining("Kafka broker unavailable");

        // Verify all 5 retry attempts were made
        verify(streamBridge, times(5)).send(anyString(), any(Message.class));

        // Verify failure metric
        assertThat(meterRegistry.counter("kafka.producer.failure").count()).isEqualTo(1.0);
    }

    @Test
    void testBestEffortDeliveryWithFailure() {
        // Given - always fail
        when(streamBridge.send(anyString(), any(Message.class))).thenReturn(false);

        // When - should NOT throw exception
        assertThatCode(() ->
            resilientKafkaProducer.sendWithRetryBestEffort("test-binding", "test-message", 123L)
        ).doesNotThrowAnyException();

        // Then - should try 5 times before giving up
        verify(streamBridge, times(5)).send(anyString(), any(Message.class));
        assertThat(meterRegistry.counter("kafka.producer.failure").count()).isEqualTo(1.0);
    }

    @Test
    void testConcurrentRetries() throws InterruptedException {
        // Given - fail first 2 times for all requests
        when(streamBridge.send(anyString(), any(Message.class))).thenReturn(false, false, true);

        // When - send multiple messages concurrently
        List<Thread> threads = new ArrayList<>();
        List<Boolean> results = new ArrayList<>();

        for (int i = 0; i < 5; i++) {
            Thread thread = new Thread(() -> {
                boolean result = resilientKafkaProducer.sendWithRetry("test-binding", "concurrent-message");
                synchronized (results) {
                    results.add(result);
                }
            });
            threads.add(thread);
            thread.start();
        }

        // Wait for all threads
        for (Thread thread : threads) {
            thread.join(10000); // 10 second timeout
        }

        // Then - all should succeed
        assertThat(results)
            .hasSize(5)
            .allMatch(r -> r);

        // Verify metrics - should have 5 successes
        await()
            .atMost(2, TimeUnit.SECONDS)
            .untilAsserted(() -> assertThat(meterRegistry.counter("kafka.producer.success").count()).isEqualTo(5.0));
    }

    @Test
    void testMetricsAccuracy() {
        // Given - various failure scenarios
        // Scenario 1: Immediate success
        when(streamBridge.send(eq("binding1"), any(Message.class))).thenReturn(true);
        resilientKafkaProducer.sendWithRetry("binding1", "message1");

        // Scenario 2: Fail once, then succeed
        when(streamBridge.send(eq("binding2"), any(Message.class))).thenReturn(false, true);
        resilientKafkaProducer.sendWithRetry("binding2", "message2");

        // Scenario 3: Complete failure
        when(streamBridge.send(eq("binding3"), any(Message.class))).thenReturn(false);
        try {
            resilientKafkaProducer.sendWithRetry("binding3", "message3");
        } catch (ResilientKafkaProducer.KafkaPublishException e) {
            // Expected
        }

        // Then - verify metrics
        await()
            .atMost(2, TimeUnit.SECONDS)
            .untilAsserted(() -> {
                assertThat(meterRegistry.counter("kafka.producer.success").count()).isEqualTo(2.0);
                assertThat(meterRegistry.counter("kafka.producer.failure").count()).isEqualTo(1.0);
                // At least 1 retry from scenario 2, plus multiple from scenario 3
                assertThat(meterRegistry.counter("kafka.producer.retry").count()).isGreaterThanOrEqualTo(4.0);
            });
    }

    @Test
    void testTimerMetricsRecorded() {
        // Given - fail twice, succeed on third (includes backoff of 1s + 2s = 3s total)
        when(streamBridge.send(anyString(), any(Message.class))).thenReturn(false, false, true);

        // When
        long startTime = System.currentTimeMillis();
        resilientKafkaProducer.sendWithRetry("test-binding", "test-message");
        long endTime = System.currentTimeMillis();

        // Then - verify timer recorded the operation
        assertThat(meterRegistry.timer("kafka.producer.send.duration").count()).isEqualTo(1L);

        // Should have taken at least 300ms (100ms + 200ms backoff with testing intervals)
        long actualDuration = endTime - startTime;
        assertThat(actualDuration).isGreaterThanOrEqualTo(280L); // Allow some tolerance

        // Timer should record approximately the same duration
        double timerDurationMs = meterRegistry.timer("kafka.producer.send.duration").totalTime(TimeUnit.MILLISECONDS);
        assertThat(timerDurationMs).isGreaterThanOrEqualTo(280.0);
    }
}
