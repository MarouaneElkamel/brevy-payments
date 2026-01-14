package com.brevy.payments.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class SubscriptionTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + (2L * Integer.MAX_VALUE));
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + (2 * Short.MAX_VALUE));

    public static Subscription getSubscriptionSample1() {
        return new Subscription().id(1L).externalId("externalId1").monthsActive(1).status("status1");
    }

    public static Subscription getSubscriptionSample2() {
        return new Subscription().id(2L).externalId("externalId2").monthsActive(2).status("status2");
    }

    public static Subscription getSubscriptionRandomSampleGenerator() {
        return new Subscription()
            .id(longCount.incrementAndGet())
            .externalId(UUID.randomUUID().toString())
            .monthsActive(intCount.incrementAndGet())
            .status(UUID.randomUUID().toString());
    }
}
