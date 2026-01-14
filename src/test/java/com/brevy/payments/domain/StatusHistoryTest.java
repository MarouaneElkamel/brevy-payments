package com.brevy.payments.domain;

import static com.brevy.payments.domain.IssueTestSamples.*;
import static com.brevy.payments.domain.StatusHistoryTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.brevy.payments.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class StatusHistoryTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(StatusHistory.class);
        StatusHistory statusHistory1 = getStatusHistorySample1();
        StatusHistory statusHistory2 = new StatusHistory();
        assertThat(statusHistory1).isNotEqualTo(statusHistory2);

        statusHistory2.setId(statusHistory1.getId());
        assertThat(statusHistory1).isEqualTo(statusHistory2);

        statusHistory2 = getStatusHistorySample2();
        assertThat(statusHistory1).isNotEqualTo(statusHistory2);
    }

    @Test
    void issueTest() {
        StatusHistory statusHistory = getStatusHistoryRandomSampleGenerator();
        Issue issueBack = getIssueRandomSampleGenerator();

        statusHistory.setIssue(issueBack);
        assertThat(statusHistory.getIssue()).isEqualTo(issueBack);

        statusHistory.issue(null);
        assertThat(statusHistory.getIssue()).isNull();
    }
}
