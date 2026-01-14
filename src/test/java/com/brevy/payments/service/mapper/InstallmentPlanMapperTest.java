package com.brevy.payments.service.mapper;

import static com.brevy.payments.domain.InstallmentPlanAsserts.*;
import static com.brevy.payments.domain.InstallmentPlanTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InstallmentPlanMapperTest {

    private InstallmentPlanMapper installmentPlanMapper;

    @BeforeEach
    void setUp() {
        installmentPlanMapper = new InstallmentPlanMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getInstallmentPlanSample1();
        var actual = installmentPlanMapper.toEntity(installmentPlanMapper.toDto(expected));
        assertInstallmentPlanAllPropertiesEquals(expected, actual);
    }
}
