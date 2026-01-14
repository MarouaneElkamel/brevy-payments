package com.brevy.payments.service.mapper;

import com.brevy.payments.domain.Decision;
import com.brevy.payments.service.dto.DecisionDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link Decision} and its DTO {@link DecisionDTO}.
 */
@Mapper(componentModel = "spring")
public interface DecisionMapper extends EntityMapper<DecisionDTO, Decision> {}
