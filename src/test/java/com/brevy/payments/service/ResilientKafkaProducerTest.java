package com.brevy.payments.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.stream.function.StreamBridge;
import org.springframework.messaging.Message;
import org.springframework.retry.support.RetryTemplate;

@ExtendWith(MockitoExtension.class)
class ResilientKafkaProducerTest {

    @Mock
    private StreamBridge streamBridge;

    private RetryTemplate retryTemplate;
    private SimpleMeterRegistry meterRegistry;
    private ResilientKafkaProducer resilientKafkaProducer;

    @BeforeEach
    void setUp() {
        // Create real retry template for testing
        retryTemplate = new RetryTemplate();

        meterRegistry = new SimpleMeterRegistry();

        resilientKafkaProducer = new ResilientKafkaProducer(streamBridge, retryTemplate, meterRegistry);
    }

    @Test
    void testSendWithRetry_SuccessOnFirstAttempt() {
        // Given
        when(streamBridge.send(anyString(), any(Message.class))).thenReturn(true);

        // When
        boolean result = resilientKafkaProducer.sendWithRetry("test-binding", "test-message");

        // Then
        assertTrue(result);
        verify(streamBridge, times(1)).send(anyString(), any(Message.class));
        assertEquals(1.0, meterRegistry.counter("kafka.producer.success").count());
        assertEquals(0.0, meterRegistry.counter("kafka.producer.failure").count());
        assertEquals(0.0, meterRegistry.counter("kafka.producer.retry").count());
    }

    @Test
    void testSendWithRetry_SuccessAfterRetries() {
        // Given - fail twice, then succeed
        when(streamBridge.send(anyString(), any(Message.class))).thenReturn(false).thenReturn(false).thenReturn(true);

        // When
        boolean result = resilientKafkaProducer.sendWithRetry("test-binding", "test-message");

        // Then
        assertTrue(result);
        verify(streamBridge, times(3)).send(anyString(), any(Message.class));
        assertEquals(1.0, meterRegistry.counter("kafka.producer.success").count());
        assertEquals(0.0, meterRegistry.counter("kafka.producer.failure").count());
        // First 2 failures are retries
        assertEquals(2.0, meterRegistry.counter("kafka.producer.retry").count());
    }

    @Test
    void testSendWithRetry_CompleteFailure() {
        // Given - always fail
        when(streamBridge.send(anyString(), any(Message.class))).thenReturn(false);

        // When/Then
        assertThrows(ResilientKafkaProducer.KafkaPublishException.class, () ->
            resilientKafkaProducer.sendWithRetry("test-binding", "test-message")
        );

        // Should try default number of times (3 by default in SimpleRetryPolicy)
        verify(streamBridge, atLeast(1)).send(anyString(), any(Message.class));
        assertEquals(0.0, meterRegistry.counter("kafka.producer.success").count());
        assertEquals(1.0, meterRegistry.counter("kafka.producer.failure").count());
    }

    @Test
    void testSendWithRetry_ExceptionThrown() {
        // Given
        when(streamBridge.send(anyString(), any(Message.class))).thenThrow(new RuntimeException("Kafka connection error"));

        // When/Then
        assertThrows(ResilientKafkaProducer.KafkaPublishException.class, () ->
            resilientKafkaProducer.sendWithRetry("test-binding", "test-message")
        );

        verify(streamBridge, atLeast(1)).send(anyString(), any(Message.class));
        assertEquals(0.0, meterRegistry.counter("kafka.producer.success").count());
        assertEquals(1.0, meterRegistry.counter("kafka.producer.failure").count());
    }

    @Test
    void testSendWithRetryBestEffort_Success() {
        // Given
        when(streamBridge.send(anyString(), any(Message.class))).thenReturn(true);

        // When - should not throw
        assertDoesNotThrow(() -> resilientKafkaProducer.sendWithRetryBestEffort("test-binding", "test-message", 123L));

        // Then
        verify(streamBridge, times(1)).send(anyString(), any(Message.class));
        assertEquals(1.0, meterRegistry.counter("kafka.producer.success").count());
    }

    @Test
    void testSendWithRetryBestEffort_Failure() {
        // Given - always fail
        when(streamBridge.send(anyString(), any(Message.class))).thenReturn(false);

        // When - should NOT throw (best effort)
        assertDoesNotThrow(() -> resilientKafkaProducer.sendWithRetryBestEffort("test-binding", "test-message", 123L));

        // Then
        verify(streamBridge, atLeast(1)).send(anyString(), any(Message.class));
        assertEquals(0.0, meterRegistry.counter("kafka.producer.success").count());
        assertEquals(1.0, meterRegistry.counter("kafka.producer.failure").count());
    }

    @Test
    void testSendWithRetry_TimerRecordsLatency() {
        // Given
        when(streamBridge.send(anyString(), any(Message.class))).thenReturn(true);

        // When
        resilientKafkaProducer.sendWithRetry("test-binding", "test-message");

        // Then
        assertEquals(1L, meterRegistry.timer("kafka.producer.send.duration").count());
        assertTrue(meterRegistry.timer("kafka.producer.send.duration").totalTime(java.util.concurrent.TimeUnit.MILLISECONDS) >= 0);
    }
}
