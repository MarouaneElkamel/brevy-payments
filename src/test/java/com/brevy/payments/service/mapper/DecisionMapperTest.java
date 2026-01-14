package com.brevy.payments.service.mapper;

import static com.brevy.payments.domain.DecisionAsserts.*;
import static com.brevy.payments.domain.DecisionTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DecisionMapperTest {

    private DecisionMapper decisionMapper;

    @BeforeEach
    void setUp() {
        decisionMapper = new DecisionMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getDecisionSample1();
        var actual = decisionMapper.toEntity(decisionMapper.toDto(expected));
        assertDecisionAllPropertiesEquals(expected, actual);
    }
}
