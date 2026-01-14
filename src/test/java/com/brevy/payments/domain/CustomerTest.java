package com.brevy.payments.domain;

import static com.brevy.payments.domain.CustomerTestSamples.*;
import static com.brevy.payments.domain.IssueTestSamples.*;
import static com.brevy.payments.domain.TransactionTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.brevy.payments.web.rest.TestUtil;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CustomerTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Customer.class);
        Customer customer1 = getCustomerSample1();
        Customer customer2 = new Customer();
        assertThat(customer1).isNotEqualTo(customer2);

        customer2.setId(customer1.getId());
        assertThat(customer1).isEqualTo(customer2);

        customer2 = getCustomerSample2();
        assertThat(customer1).isNotEqualTo(customer2);
    }

    @Test
    void transactionsTest() {
        Customer customer = getCustomerRandomSampleGenerator();
        Transaction transactionBack = getTransactionRandomSampleGenerator();

        customer.addTransactions(transactionBack);
        assertThat(customer.getTransactions()).containsOnly(transactionBack);
        assertThat(transactionBack.getCustomer()).isEqualTo(customer);

        customer.removeTransactions(transactionBack);
        assertThat(customer.getTransactions()).doesNotContain(transactionBack);
        assertThat(transactionBack.getCustomer()).isNull();

        customer.transactions(new HashSet<>(Set.of(transactionBack)));
        assertThat(customer.getTransactions()).containsOnly(transactionBack);
        assertThat(transactionBack.getCustomer()).isEqualTo(customer);

        customer.setTransactions(new HashSet<>());
        assertThat(customer.getTransactions()).doesNotContain(transactionBack);
        assertThat(transactionBack.getCustomer()).isNull();
    }

    @Test
    void issuesTest() {
        Customer customer = getCustomerRandomSampleGenerator();
        Issue issueBack = getIssueRandomSampleGenerator();

        customer.addIssues(issueBack);
        assertThat(customer.getIssues()).containsOnly(issueBack);
        assertThat(issueBack.getCustomer()).isEqualTo(customer);

        customer.removeIssues(issueBack);
        assertThat(customer.getIssues()).doesNotContain(issueBack);
        assertThat(issueBack.getCustomer()).isNull();

        customer.issues(new HashSet<>(Set.of(issueBack)));
        assertThat(customer.getIssues()).containsOnly(issueBack);
        assertThat(issueBack.getCustomer()).isEqualTo(customer);

        customer.setIssues(new HashSet<>());
        assertThat(customer.getIssues()).doesNotContain(issueBack);
        assertThat(issueBack.getCustomer()).isNull();
    }
}
