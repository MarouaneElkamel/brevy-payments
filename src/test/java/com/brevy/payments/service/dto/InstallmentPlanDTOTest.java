package com.brevy.payments.service.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.brevy.payments.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class InstallmentPlanDTOTest {

    @Test
    void dtoEqualsVerifier() throws Exception {
        TestUtil.equalsVerifier(InstallmentPlanDTO.class);
        InstallmentPlanDTO installmentPlanDTO1 = new InstallmentPlanDTO();
        installmentPlanDTO1.setId(1L);
        InstallmentPlanDTO installmentPlanDTO2 = new InstallmentPlanDTO();
        assertThat(installmentPlanDTO1).isNotEqualTo(installmentPlanDTO2);
        installmentPlanDTO2.setId(installmentPlanDTO1.getId());
        assertThat(installmentPlanDTO1).isEqualTo(installmentPlanDTO2);
        installmentPlanDTO2.setId(2L);
        assertThat(installmentPlanDTO1).isNotEqualTo(installmentPlanDTO2);
        installmentPlanDTO1.setId(null);
        assertThat(installmentPlanDTO1).isNotEqualTo(installmentPlanDTO2);
    }
}
