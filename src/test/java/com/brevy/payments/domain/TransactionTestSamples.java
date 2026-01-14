package com.brevy.payments.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public class TransactionTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + (2L * Integer.MAX_VALUE));

    public static Transaction getTransactionSample1() {
        return new Transaction()
            .id(1L)
            .externalId("externalId1")
            .merchant("merchant1")
            .paymentMethod("paymentMethod1")
            .status("status1")
            .failureReason("failureReason1");
    }

    public static Transaction getTransactionSample2() {
        return new Transaction()
            .id(2L)
            .externalId("externalId2")
            .merchant("merchant2")
            .paymentMethod("paymentMethod2")
            .status("status2")
            .failureReason("failureReason2");
    }

    public static Transaction getTransactionRandomSampleGenerator() {
        return new Transaction()
            .id(longCount.incrementAndGet())
            .externalId(UUID.randomUUID().toString())
            .merchant(UUID.randomUUID().toString())
            .paymentMethod(UUID.randomUUID().toString())
            .status(UUID.randomUUID().toString())
            .failureReason(UUID.randomUUID().toString());
    }
}
