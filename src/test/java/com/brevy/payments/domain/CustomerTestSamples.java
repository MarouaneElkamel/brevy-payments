package com.brevy.payments.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class CustomerTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + (2L * Integer.MAX_VALUE));
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + (2 * Short.MAX_VALUE));

    public static Customer getCustomerSample1() {
        return new Customer()
            .id(1L)
            .externalId("externalId1")
            .email("email1")
            .name("name1")
            .lifetimeTransactions(1)
            .successfulPayments(1)
            .failedPayments(1)
            .disputesFiled(1)
            .disputesWon(1)
            .currentInstallmentPlans(1);
    }

    public static Customer getCustomerSample2() {
        return new Customer()
            .id(2L)
            .externalId("externalId2")
            .email("email2")
            .name("name2")
            .lifetimeTransactions(2)
            .successfulPayments(2)
            .failedPayments(2)
            .disputesFiled(2)
            .disputesWon(2)
            .currentInstallmentPlans(2);
    }

    public static Customer getCustomerRandomSampleGenerator() {
        return new Customer()
            .id(longCount.incrementAndGet())
            .externalId(UUID.randomUUID().toString())
            .email(UUID.randomUUID().toString())
            .name(UUID.randomUUID().toString())
            .lifetimeTransactions(intCount.incrementAndGet())
            .successfulPayments(intCount.incrementAndGet())
            .failedPayments(intCount.incrementAndGet())
            .disputesFiled(intCount.incrementAndGet())
            .disputesWon(intCount.incrementAndGet())
            .currentInstallmentPlans(intCount.incrementAndGet());
    }
}
