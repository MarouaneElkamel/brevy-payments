package com.brevy.payments.service;

import com.brevy.payments.domain.*; // for static metamodels
import com.brevy.payments.domain.Issue;
import com.brevy.payments.repository.IssueRepository;
import com.brevy.payments.service.criteria.IssueCriteria;
import com.brevy.payments.service.dto.IssueDTO;
import com.brevy.payments.service.mapper.IssueMapper;
import jakarta.persistence.criteria.JoinType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.jhipster.service.QueryService;

/**
 * Service for executing complex queries for {@link Issue} entities in the database.
 * The main input is a {@link IssueCriteria} which gets converted to {@link Specification},
 * in a way that all the filters must apply.
 * It returns a {@link Page} of {@link IssueDTO} which fulfills the criteria.
 */
@Service
@Transactional(readOnly = true)
public class IssueQueryService extends QueryService<Issue> {

    private static final Logger LOG = LoggerFactory.getLogger(IssueQueryService.class);

    private final IssueRepository issueRepository;

    private final IssueMapper issueMapper;

    public IssueQueryService(IssueRepository issueRepository, IssueMapper issueMapper) {
        this.issueRepository = issueRepository;
        this.issueMapper = issueMapper;
    }

    /**
     * Return a {@link Page} of {@link IssueDTO} which matches the criteria from the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @param page The page, which should be returned.
     * @return the matching entities.
     */
    @Transactional(readOnly = true)
    public Page<IssueDTO> findByCriteria(IssueCriteria criteria, Pageable page) {
        LOG.debug("find by criteria : {}, page: {}", criteria, page);
        final Specification<Issue> specification = createSpecification(criteria);
        return issueRepository.findAll(specification, page).map(issueMapper::toDto);
    }

    /**
     * Return the number of matching entities in the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the number of matching entities.
     */
    @Transactional(readOnly = true)
    public long countByCriteria(IssueCriteria criteria) {
        LOG.debug("count by criteria : {}", criteria);
        final Specification<Issue> specification = createSpecification(criteria);
        return issueRepository.count(specification);
    }

    /**
     * Function to convert {@link IssueCriteria} to a {@link Specification}
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching {@link Specification} of the entity.
     */
    protected Specification<Issue> createSpecification(IssueCriteria criteria) {
        Specification<Issue> specification = Specification.unrestricted();
        if (criteria != null) {
            // This has to be called first, because the distinct method returns null
            specification = Specification.allOf(
                Boolean.TRUE.equals(criteria.getDistinct()) ? distinct(criteria.getDistinct()) : null,
                buildRangeSpecification(criteria.getId(), Issue_.id),
                buildStringSpecification(criteria.getExternalId(), Issue_.externalId),
                buildSpecification(criteria.getType(), Issue_.type),
                buildSpecification(criteria.getStatus(), Issue_.status),
                buildSpecification(criteria.getPriority(), Issue_.priority),
                buildRangeSpecification(criteria.getAmount(), Issue_.amount),
                buildStringSpecification(criteria.getMerchant(), Issue_.merchant),
                buildStringSpecification(criteria.getErrorCode(), Issue_.errorCode),
                buildRangeSpecification(criteria.getAutoRetryCount(), Issue_.autoRetryCount),
                buildSpecification(criteria.getIsRecurring(), Issue_.isRecurring),
                buildRangeSpecification(criteria.getInstallmentNumber(), Issue_.installmentNumber),
                buildRangeSpecification(criteria.getInstallmentsTotal(), Issue_.installmentsTotal),
                buildRangeSpecification(criteria.getAmountDue(), Issue_.amountDue),
                buildRangeSpecification(criteria.getDaysOverdue(), Issue_.daysOverdue),
                buildStringSpecification(criteria.getReason(), Issue_.reason),
                buildRangeSpecification(criteria.getDaysSincePurchase(), Issue_.daysSincePurchase),
                buildSpecification(criteria.getIsInstallmentPlan(), Issue_.isInstallmentPlan),
                buildRangeSpecification(criteria.getInstallmentsPaid(), Issue_.installmentsPaid),
                buildSpecification(criteria.getAiRecommendation(), Issue_.aiRecommendation),
                buildRangeSpecification(criteria.getAiConfidence(), Issue_.aiConfidence),
                buildRangeSpecification(criteria.getCreatedAt(), Issue_.createdAt),
                buildRangeSpecification(criteria.getUpdatedAt(), Issue_.updatedAt),
                buildSpecification(criteria.getDecisionId(), root -> root.join(Issue_.decision, JoinType.LEFT).get(Decision_.id)),
                buildSpecification(criteria.getStatusHistoryId(), root ->
                    root.join(Issue_.statusHistories, JoinType.LEFT).get(StatusHistory_.id)
                ),
                buildSpecification(criteria.getCustomerId(), root -> root.join(Issue_.customer, JoinType.LEFT).get(Customer_.id)),
                buildSpecification(criteria.getTransactionId(), root -> root.join(Issue_.transaction, JoinType.LEFT).get(Transaction_.id))
            );
        }
        return specification;
    }
}
