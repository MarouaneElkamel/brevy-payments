package com.brevy.payments.service.mapper;

import com.brevy.payments.domain.Shipping;
import com.brevy.payments.service.dto.ShippingDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link Shipping} and its DTO {@link ShippingDTO}.
 */
@Mapper(componentModel = "spring")
public interface ShippingMapper extends EntityMapper<ShippingDTO, Shipping> {}
