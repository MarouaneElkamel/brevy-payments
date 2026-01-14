package com.brevy.payments.service.mapper;

import com.brevy.payments.domain.Customer;
import com.brevy.payments.domain.InstallmentPlan;
import com.brevy.payments.domain.Shipping;
import com.brevy.payments.domain.Subscription;
import com.brevy.payments.domain.Transaction;
import com.brevy.payments.service.dto.CustomerDTO;
import com.brevy.payments.service.dto.InstallmentPlanDTO;
import com.brevy.payments.service.dto.ShippingDTO;
import com.brevy.payments.service.dto.SubscriptionDTO;
import com.brevy.payments.service.dto.TransactionDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link Transaction} and its DTO {@link TransactionDTO}.
 */
@Mapper(componentModel = "spring")
public interface TransactionMapper extends EntityMapper<TransactionDTO, Transaction> {
    @Mapping(target = "installmentPlan", source = "installmentPlan", qualifiedByName = "installmentPlanId")
    @Mapping(target = "shipping", source = "shipping", qualifiedByName = "shippingId")
    @Mapping(target = "subscription", source = "subscription", qualifiedByName = "subscriptionId")
    @Mapping(target = "customer", source = "customer", qualifiedByName = "customerId")
    TransactionDTO toDto(Transaction s);

    @Named("installmentPlanId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    InstallmentPlanDTO toDtoInstallmentPlanId(InstallmentPlan installmentPlan);

    @Named("shippingId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    ShippingDTO toDtoShippingId(Shipping shipping);

    @Named("subscriptionId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    SubscriptionDTO toDtoSubscriptionId(Subscription subscription);

    @Named("customerId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    CustomerDTO toDtoCustomerId(Customer customer);
}
