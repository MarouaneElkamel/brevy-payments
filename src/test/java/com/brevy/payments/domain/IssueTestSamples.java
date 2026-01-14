package com.brevy.payments.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class IssueTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + (2L * Integer.MAX_VALUE));
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + (2 * Short.MAX_VALUE));

    public static Issue getIssueSample1() {
        return new Issue()
            .id(1L)
            .externalId("externalId1")
            .merchant("merchant1")
            .errorCode("errorCode1")
            .autoRetryCount(1)
            .installmentNumber(1)
            .installmentsTotal(1)
            .daysOverdue(1)
            .reason("reason1")
            .daysSincePurchase(1)
            .installmentsPaid(1);
    }

    public static Issue getIssueSample2() {
        return new Issue()
            .id(2L)
            .externalId("externalId2")
            .merchant("merchant2")
            .errorCode("errorCode2")
            .autoRetryCount(2)
            .installmentNumber(2)
            .installmentsTotal(2)
            .daysOverdue(2)
            .reason("reason2")
            .daysSincePurchase(2)
            .installmentsPaid(2);
    }

    public static Issue getIssueRandomSampleGenerator() {
        return new Issue()
            .id(longCount.incrementAndGet())
            .externalId(UUID.randomUUID().toString())
            .merchant(UUID.randomUUID().toString())
            .errorCode(UUID.randomUUID().toString())
            .autoRetryCount(intCount.incrementAndGet())
            .installmentNumber(intCount.incrementAndGet())
            .installmentsTotal(intCount.incrementAndGet())
            .daysOverdue(intCount.incrementAndGet())
            .reason(UUID.randomUUID().toString())
            .daysSincePurchase(intCount.incrementAndGet())
            .installmentsPaid(intCount.incrementAndGet());
    }
}
