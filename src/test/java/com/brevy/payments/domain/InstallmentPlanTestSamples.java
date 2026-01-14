package com.brevy.payments.domain;

import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class InstallmentPlanTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + (2L * Integer.MAX_VALUE));
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + (2 * Short.MAX_VALUE));

    public static InstallmentPlan getInstallmentPlanSample1() {
        return new InstallmentPlan().id(1L).totalInstallments(1).installmentsPaid(1);
    }

    public static InstallmentPlan getInstallmentPlanSample2() {
        return new InstallmentPlan().id(2L).totalInstallments(2).installmentsPaid(2);
    }

    public static InstallmentPlan getInstallmentPlanRandomSampleGenerator() {
        return new InstallmentPlan()
            .id(longCount.incrementAndGet())
            .totalInstallments(intCount.incrementAndGet())
            .installmentsPaid(intCount.incrementAndGet());
    }
}
