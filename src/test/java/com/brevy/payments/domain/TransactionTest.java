package com.brevy.payments.domain;

import static com.brevy.payments.domain.CustomerTestSamples.*;
import static com.brevy.payments.domain.InstallmentPlanTestSamples.*;
import static com.brevy.payments.domain.IssueTestSamples.*;
import static com.brevy.payments.domain.ShippingTestSamples.*;
import static com.brevy.payments.domain.SubscriptionTestSamples.*;
import static com.brevy.payments.domain.TransactionTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.brevy.payments.web.rest.TestUtil;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TransactionTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Transaction.class);
        Transaction transaction1 = getTransactionSample1();
        Transaction transaction2 = new Transaction();
        assertThat(transaction1).isNotEqualTo(transaction2);

        transaction2.setId(transaction1.getId());
        assertThat(transaction1).isEqualTo(transaction2);

        transaction2 = getTransactionSample2();
        assertThat(transaction1).isNotEqualTo(transaction2);
    }

    @Test
    void installmentPlanTest() {
        Transaction transaction = getTransactionRandomSampleGenerator();
        InstallmentPlan installmentPlanBack = getInstallmentPlanRandomSampleGenerator();

        transaction.setInstallmentPlan(installmentPlanBack);
        assertThat(transaction.getInstallmentPlan()).isEqualTo(installmentPlanBack);

        transaction.installmentPlan(null);
        assertThat(transaction.getInstallmentPlan()).isNull();
    }

    @Test
    void shippingTest() {
        Transaction transaction = getTransactionRandomSampleGenerator();
        Shipping shippingBack = getShippingRandomSampleGenerator();

        transaction.setShipping(shippingBack);
        assertThat(transaction.getShipping()).isEqualTo(shippingBack);

        transaction.shipping(null);
        assertThat(transaction.getShipping()).isNull();
    }

    @Test
    void subscriptionTest() {
        Transaction transaction = getTransactionRandomSampleGenerator();
        Subscription subscriptionBack = getSubscriptionRandomSampleGenerator();

        transaction.setSubscription(subscriptionBack);
        assertThat(transaction.getSubscription()).isEqualTo(subscriptionBack);

        transaction.subscription(null);
        assertThat(transaction.getSubscription()).isNull();
    }

    @Test
    void customerTest() {
        Transaction transaction = getTransactionRandomSampleGenerator();
        Customer customerBack = getCustomerRandomSampleGenerator();

        transaction.setCustomer(customerBack);
        assertThat(transaction.getCustomer()).isEqualTo(customerBack);

        transaction.customer(null);
        assertThat(transaction.getCustomer()).isNull();
    }

    @Test
    void issuesTest() {
        Transaction transaction = getTransactionRandomSampleGenerator();
        Issue issueBack = getIssueRandomSampleGenerator();

        transaction.addIssues(issueBack);
        assertThat(transaction.getIssues()).containsOnly(issueBack);
        assertThat(issueBack.getTransaction()).isEqualTo(transaction);

        transaction.removeIssues(issueBack);
        assertThat(transaction.getIssues()).doesNotContain(issueBack);
        assertThat(issueBack.getTransaction()).isNull();

        transaction.issues(new HashSet<>(Set.of(issueBack)));
        assertThat(transaction.getIssues()).containsOnly(issueBack);
        assertThat(issueBack.getTransaction()).isEqualTo(transaction);

        transaction.setIssues(new HashSet<>());
        assertThat(transaction.getIssues()).doesNotContain(issueBack);
        assertThat(issueBack.getTransaction()).isNull();
    }
}
