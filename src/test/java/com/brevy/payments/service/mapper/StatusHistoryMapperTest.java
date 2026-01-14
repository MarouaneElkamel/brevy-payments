package com.brevy.payments.service.mapper;

import static com.brevy.payments.domain.StatusHistoryAsserts.*;
import static com.brevy.payments.domain.StatusHistoryTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StatusHistoryMapperTest {

    private StatusHistoryMapper statusHistoryMapper;

    @BeforeEach
    void setUp() {
        statusHistoryMapper = new StatusHistoryMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getStatusHistorySample1();
        var actual = statusHistoryMapper.toEntity(statusHistoryMapper.toDto(expected));
        assertStatusHistoryAllPropertiesEquals(expected, actual);
    }
}
