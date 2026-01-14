package com.brevy.payments.domain;

import static com.brevy.payments.domain.DecisionTestSamples.*;
import static com.brevy.payments.domain.IssueTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.brevy.payments.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class DecisionTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Decision.class);
        Decision decision1 = getDecisionSample1();
        Decision decision2 = new Decision();
        assertThat(decision1).isNotEqualTo(decision2);

        decision2.setId(decision1.getId());
        assertThat(decision1).isEqualTo(decision2);

        decision2 = getDecisionSample2();
        assertThat(decision1).isNotEqualTo(decision2);
    }

    @Test
    void issueTest() {
        Decision decision = getDecisionRandomSampleGenerator();
        Issue issueBack = getIssueRandomSampleGenerator();

        decision.setIssue(issueBack);
        assertThat(decision.getIssue()).isEqualTo(issueBack);
        assertThat(issueBack.getDecision()).isEqualTo(decision);

        decision.issue(null);
        assertThat(decision.getIssue()).isNull();
        assertThat(issueBack.getDecision()).isNull();
    }
}
