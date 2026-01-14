package com.brevy.payments.domain;

import static com.brevy.payments.domain.CustomerTestSamples.*;
import static com.brevy.payments.domain.DecisionTestSamples.*;
import static com.brevy.payments.domain.IssueTestSamples.*;
import static com.brevy.payments.domain.StatusHistoryTestSamples.*;
import static com.brevy.payments.domain.TransactionTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.brevy.payments.web.rest.TestUtil;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class IssueTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Issue.class);
        Issue issue1 = getIssueSample1();
        Issue issue2 = new Issue();
        assertThat(issue1).isNotEqualTo(issue2);

        issue2.setId(issue1.getId());
        assertThat(issue1).isEqualTo(issue2);

        issue2 = getIssueSample2();
        assertThat(issue1).isNotEqualTo(issue2);
    }

    @Test
    void decisionTest() {
        Issue issue = getIssueRandomSampleGenerator();
        Decision decisionBack = getDecisionRandomSampleGenerator();

        issue.setDecision(decisionBack);
        assertThat(issue.getDecision()).isEqualTo(decisionBack);

        issue.decision(null);
        assertThat(issue.getDecision()).isNull();
    }

    @Test
    void statusHistoryTest() {
        Issue issue = getIssueRandomSampleGenerator();
        StatusHistory statusHistoryBack = getStatusHistoryRandomSampleGenerator();

        issue.addStatusHistory(statusHistoryBack);
        assertThat(issue.getStatusHistories()).containsOnly(statusHistoryBack);
        assertThat(statusHistoryBack.getIssue()).isEqualTo(issue);

        issue.removeStatusHistory(statusHistoryBack);
        assertThat(issue.getStatusHistories()).doesNotContain(statusHistoryBack);
        assertThat(statusHistoryBack.getIssue()).isNull();

        issue.statusHistories(new HashSet<>(Set.of(statusHistoryBack)));
        assertThat(issue.getStatusHistories()).containsOnly(statusHistoryBack);
        assertThat(statusHistoryBack.getIssue()).isEqualTo(issue);

        issue.setStatusHistories(new HashSet<>());
        assertThat(issue.getStatusHistories()).doesNotContain(statusHistoryBack);
        assertThat(statusHistoryBack.getIssue()).isNull();
    }

    @Test
    void customerTest() {
        Issue issue = getIssueRandomSampleGenerator();
        Customer customerBack = getCustomerRandomSampleGenerator();

        issue.setCustomer(customerBack);
        assertThat(issue.getCustomer()).isEqualTo(customerBack);

        issue.customer(null);
        assertThat(issue.getCustomer()).isNull();
    }

    @Test
    void transactionTest() {
        Issue issue = getIssueRandomSampleGenerator();
        Transaction transactionBack = getTransactionRandomSampleGenerator();

        issue.setTransaction(transactionBack);
        assertThat(issue.getTransaction()).isEqualTo(transactionBack);

        issue.transaction(null);
        assertThat(issue.getTransaction()).isNull();
    }
}
