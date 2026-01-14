package com.brevy.payments.service.mapper;

import com.brevy.payments.domain.Issue;
import com.brevy.payments.domain.StatusHistory;
import com.brevy.payments.service.dto.IssueDTO;
import com.brevy.payments.service.dto.StatusHistoryDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link StatusHistory} and its DTO {@link StatusHistoryDTO}.
 */
@Mapper(componentModel = "spring")
public interface StatusHistoryMapper extends EntityMapper<StatusHistoryDTO, StatusHistory> {
    @Mapping(target = "issue", source = "issue", qualifiedByName = "issueId")
    StatusHistoryDTO toDto(StatusHistory s);

    @Named("issueId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    IssueDTO toDtoIssueId(Issue issue);
}
