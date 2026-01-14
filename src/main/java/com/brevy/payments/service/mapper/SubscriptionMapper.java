package com.brevy.payments.service.mapper;

import com.brevy.payments.domain.Subscription;
import com.brevy.payments.service.dto.SubscriptionDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link Subscription} and its DTO {@link SubscriptionDTO}.
 */
@Mapper(componentModel = "spring")
public interface SubscriptionMapper extends EntityMapper<SubscriptionDTO, Subscription> {}
