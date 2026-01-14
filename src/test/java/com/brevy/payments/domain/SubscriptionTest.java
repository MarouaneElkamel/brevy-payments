package com.brevy.payments.domain;

import static com.brevy.payments.domain.SubscriptionTestSamples.*;
import static com.brevy.payments.domain.TransactionTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.brevy.payments.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class SubscriptionTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Subscription.class);
        Subscription subscription1 = getSubscriptionSample1();
        Subscription subscription2 = new Subscription();
        assertThat(subscription1).isNotEqualTo(subscription2);

        subscription2.setId(subscription1.getId());
        assertThat(subscription1).isEqualTo(subscription2);

        subscription2 = getSubscriptionSample2();
        assertThat(subscription1).isNotEqualTo(subscription2);
    }

    @Test
    void transactionTest() {
        Subscription subscription = getSubscriptionRandomSampleGenerator();
        Transaction transactionBack = getTransactionRandomSampleGenerator();

        subscription.setTransaction(transactionBack);
        assertThat(subscription.getTransaction()).isEqualTo(transactionBack);
        assertThat(transactionBack.getSubscription()).isEqualTo(subscription);

        subscription.transaction(null);
        assertThat(subscription.getTransaction()).isNull();
        assertThat(transactionBack.getSubscription()).isNull();
    }
}
