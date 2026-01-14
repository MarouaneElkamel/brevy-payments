package com.brevy.payments.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public class StatusHistoryTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + (2L * Integer.MAX_VALUE));

    public static StatusHistory getStatusHistorySample1() {
        return new StatusHistory().id(1L).transitionNote("transitionNote1");
    }

    public static StatusHistory getStatusHistorySample2() {
        return new StatusHistory().id(2L).transitionNote("transitionNote2");
    }

    public static StatusHistory getStatusHistoryRandomSampleGenerator() {
        return new StatusHistory().id(longCount.incrementAndGet()).transitionNote(UUID.randomUUID().toString());
    }
}
