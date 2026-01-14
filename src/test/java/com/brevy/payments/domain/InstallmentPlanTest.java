package com.brevy.payments.domain;

import static com.brevy.payments.domain.InstallmentPlanTestSamples.*;
import static com.brevy.payments.domain.TransactionTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.brevy.payments.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class InstallmentPlanTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(InstallmentPlan.class);
        InstallmentPlan installmentPlan1 = getInstallmentPlanSample1();
        InstallmentPlan installmentPlan2 = new InstallmentPlan();
        assertThat(installmentPlan1).isNotEqualTo(installmentPlan2);

        installmentPlan2.setId(installmentPlan1.getId());
        assertThat(installmentPlan1).isEqualTo(installmentPlan2);

        installmentPlan2 = getInstallmentPlanSample2();
        assertThat(installmentPlan1).isNotEqualTo(installmentPlan2);
    }

    @Test
    void transactionTest() {
        InstallmentPlan installmentPlan = getInstallmentPlanRandomSampleGenerator();
        Transaction transactionBack = getTransactionRandomSampleGenerator();

        installmentPlan.setTransaction(transactionBack);
        assertThat(installmentPlan.getTransaction()).isEqualTo(transactionBack);
        assertThat(transactionBack.getInstallmentPlan()).isEqualTo(installmentPlan);

        installmentPlan.transaction(null);
        assertThat(installmentPlan.getTransaction()).isNull();
        assertThat(transactionBack.getInstallmentPlan()).isNull();
    }
}
