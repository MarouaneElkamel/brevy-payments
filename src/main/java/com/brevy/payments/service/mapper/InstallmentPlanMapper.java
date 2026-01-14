package com.brevy.payments.service.mapper;

import com.brevy.payments.domain.InstallmentPlan;
import com.brevy.payments.service.dto.InstallmentPlanDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link InstallmentPlan} and its DTO {@link InstallmentPlanDTO}.
 */
@Mapper(componentModel = "spring")
public interface InstallmentPlanMapper extends EntityMapper<InstallmentPlanDTO, InstallmentPlan> {}
