package com.brevy.payments.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.retry.backoff.ExponentialBackOffPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;

/**
 * Configuration for Kafka retry with exponential backoff.
 */
@Configuration
@EnableRetry
public class KafkaRetryConfiguration {

    /**
     * Creates a RetryTemplate with exponential backoff for Kafka operations.
     *
     * Retry policy:
     * - Maximum 5 retry attempts
     * - Initial interval: 1000ms (1 second)
     * - Multiplier: 2.0 (doubles each time)
     * - Max interval: 10000ms (10 seconds)
     *
     * This results in retry delays of: 1s, 2s, 4s, 8s, 10s
     * Total maximum time: ~25 seconds
     *
     * @return configured RetryTemplate
     */
    @Bean(name = "kafkaRetryTemplate")
    public RetryTemplate kafkaRetryTemplate() {
        RetryTemplate retryTemplate = new RetryTemplate();

        // Configure exponential backoff
        ExponentialBackOffPolicy backOffPolicy = new ExponentialBackOffPolicy();
        backOffPolicy.setInitialInterval(1000); // 1 second
        backOffPolicy.setMultiplier(2.0); // double each time
        backOffPolicy.setMaxInterval(10000); // cap at 10 seconds

        // Configure retry policy
        SimpleRetryPolicy retryPolicy = new SimpleRetryPolicy();
        retryPolicy.setMaxAttempts(5); // total 5 attempts (1 initial + 4 retries)

        retryTemplate.setBackOffPolicy(backOffPolicy);
        retryTemplate.setRetryPolicy(retryPolicy);

        return retryTemplate;
    }
}
