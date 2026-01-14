package com.brevy.payments.service.mapper;

import com.brevy.payments.domain.Customer;
import com.brevy.payments.domain.Decision;
import com.brevy.payments.domain.Issue;
import com.brevy.payments.domain.Transaction;
import com.brevy.payments.service.dto.CustomerDTO;
import com.brevy.payments.service.dto.DecisionDTO;
import com.brevy.payments.service.dto.IssueDTO;
import com.brevy.payments.service.dto.TransactionDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link Issue} and its DTO {@link IssueDTO}.
 */
@Mapper(componentModel = "spring")
public interface IssueMapper extends EntityMapper<IssueDTO, Issue> {
    @Mapping(target = "decision", source = "decision", qualifiedByName = "decisionId")
    @Mapping(target = "customer", source = "customer", qualifiedByName = "customerId")
    @Mapping(target = "transaction", source = "transaction", qualifiedByName = "transactionId")
    IssueDTO toDto(Issue s);

    @Named("decisionId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    DecisionDTO toDtoDecisionId(Decision decision);

    @Named("customerId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    CustomerDTO toDtoCustomerId(Customer customer);

    @Named("transactionId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    TransactionDTO toDtoTransactionId(Transaction transaction);
}
