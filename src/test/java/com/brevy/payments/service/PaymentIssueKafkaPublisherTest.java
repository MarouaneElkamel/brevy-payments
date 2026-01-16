package com.brevy.payments.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentIssueKafkaPublisherTest {

    @Mock
    private ResilientKafkaProducer resilientKafkaProducer;

    private ObjectMapper objectMapper;
    private PaymentIssueKafkaPublisher publisher;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        publisher = new PaymentIssueKafkaPublisher(resilientKafkaProducer, objectMapper);
    }

    @Test
    void testPublishIssueCreated() {
        // Given
        Long issueId = 123L;
        when(resilientKafkaProducer.sendWithRetry(anyString(), anyString())).thenReturn(true);

        // When
        publisher.publishIssueCreated(issueId);

        // Then
        ArgumentCaptor<String> bindingCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> messageCaptor = ArgumentCaptor.forClass(String.class);
        verify(resilientKafkaProducer).sendWithRetry(bindingCaptor.capture(), messageCaptor.capture());

        assertEquals("kafkaProducer-out-0", bindingCaptor.getValue());
        assertTrue(messageCaptor.getValue().contains("\"issueId\":123"));
        assertTrue(messageCaptor.getValue().contains("\"eventType\":\"ISSUE_CREATED\""));
        assertTrue(messageCaptor.getValue().contains("\"timestamp\""));
    }

    @Test
    void testPublishIssueUpdated() {
        // Given
        Long issueId = 456L;
        when(resilientKafkaProducer.sendWithRetry(anyString(), anyString())).thenReturn(true);

        // When
        publisher.publishIssueUpdated(issueId);

        // Then
        ArgumentCaptor<String> messageCaptor = ArgumentCaptor.forClass(String.class);
        verify(resilientKafkaProducer).sendWithRetry(eq("kafkaProducer-out-0"), messageCaptor.capture());

        assertTrue(messageCaptor.getValue().contains("\"issueId\":456"));
        assertTrue(messageCaptor.getValue().contains("\"eventType\":\"ISSUE_UPDATED\""));
    }

    @Test
    void testPublishIssueEvent_Success() {
        // Given
        Long issueId = 789L;
        String eventType = "ISSUE_CREATED";
        when(resilientKafkaProducer.sendWithRetry(anyString(), anyString())).thenReturn(true);

        // When
        assertDoesNotThrow(() -> publisher.publishIssueEvent(issueId, eventType));

        // Then
        verify(resilientKafkaProducer, times(1)).sendWithRetry(anyString(), anyString());
    }

    @Test
    void testPublishIssueEvent_KafkaFailure() {
        // Given
        Long issueId = 789L;
        String eventType = "ISSUE_CREATED";
        when(resilientKafkaProducer.sendWithRetry(anyString(), anyString())).thenThrow(
            new ResilientKafkaProducer.KafkaPublishException("Kafka is down")
        );

        // When/Then
        RuntimeException exception = assertThrows(RuntimeException.class, () -> publisher.publishIssueEvent(issueId, eventType));

        assertTrue(exception.getMessage().contains("Failed to publish issue to Kafka after retries"));
        verify(resilientKafkaProducer, times(1)).sendWithRetry(anyString(), anyString());
    }
}
