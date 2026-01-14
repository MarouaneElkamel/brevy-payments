package com.brevy.payments.service;

import com.brevy.payments.domain.*; // for static metamodels
import com.brevy.payments.domain.Transaction;
import com.brevy.payments.repository.TransactionRepository;
import com.brevy.payments.service.criteria.TransactionCriteria;
import com.brevy.payments.service.dto.TransactionDTO;
import com.brevy.payments.service.mapper.TransactionMapper;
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
 * Service for executing complex queries for {@link Transaction} entities in the database.
 * The main input is a {@link TransactionCriteria} which gets converted to {@link Specification},
 * in a way that all the filters must apply.
 * It returns a {@link Page} of {@link TransactionDTO} which fulfills the criteria.
 */
@Service
@Transactional(readOnly = true)
public class TransactionQueryService extends QueryService<Transaction> {

    private static final Logger LOG = LoggerFactory.getLogger(TransactionQueryService.class);

    private final TransactionRepository transactionRepository;

    private final TransactionMapper transactionMapper;

    public TransactionQueryService(TransactionRepository transactionRepository, TransactionMapper transactionMapper) {
        this.transactionRepository = transactionRepository;
        this.transactionMapper = transactionMapper;
    }

    /**
     * Return a {@link Page} of {@link TransactionDTO} which matches the criteria from the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @param page The page, which should be returned.
     * @return the matching entities.
     */
    @Transactional(readOnly = true)
    public Page<TransactionDTO> findByCriteria(TransactionCriteria criteria, Pageable page) {
        LOG.debug("find by criteria : {}, page: {}", criteria, page);
        final Specification<Transaction> specification = createSpecification(criteria);
        return transactionRepository.findAll(specification, page).map(transactionMapper::toDto);
    }

    /**
     * Return the number of matching entities in the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the number of matching entities.
     */
    @Transactional(readOnly = true)
    public long countByCriteria(TransactionCriteria criteria) {
        LOG.debug("count by criteria : {}", criteria);
        final Specification<Transaction> specification = createSpecification(criteria);
        return transactionRepository.count(specification);
    }

    /**
     * Function to convert {@link TransactionCriteria} to a {@link Specification}
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching {@link Specification} of the entity.
     */
    protected Specification<Transaction> createSpecification(TransactionCriteria criteria) {
        Specification<Transaction> specification = Specification.unrestricted();
        if (criteria != null) {
            // This has to be called first, because the distinct method returns null
            specification = Specification.allOf(
                Boolean.TRUE.equals(criteria.getDistinct()) ? distinct(criteria.getDistinct()) : null,
                buildRangeSpecification(criteria.getId(), Transaction_.id),
                buildStringSpecification(criteria.getExternalId(), Transaction_.externalId),
                buildStringSpecification(criteria.getMerchant(), Transaction_.merchant),
                buildRangeSpecification(criteria.getAmount(), Transaction_.amount),
                buildStringSpecification(criteria.getPaymentMethod(), Transaction_.paymentMethod),
                buildStringSpecification(criteria.getStatus(), Transaction_.status),
                buildStringSpecification(criteria.getFailureReason(), Transaction_.failureReason),
                buildSpecification(criteria.getIsRecurring(), Transaction_.isRecurring),
                buildRangeSpecification(criteria.getCreatedAt(), Transaction_.createdAt),
                buildSpecification(criteria.getInstallmentPlanId(), root ->
                    root.join(Transaction_.installmentPlan, JoinType.LEFT).get(InstallmentPlan_.id)
                ),
                buildSpecification(criteria.getShippingId(), root -> root.join(Transaction_.shipping, JoinType.LEFT).get(Shipping_.id)),
                buildSpecification(criteria.getSubscriptionId(), root ->
                    root.join(Transaction_.subscription, JoinType.LEFT).get(Subscription_.id)
                ),
                buildSpecification(criteria.getCustomerId(), root -> root.join(Transaction_.customer, JoinType.LEFT).get(Customer_.id)),
                buildSpecification(criteria.getIssuesId(), root -> root.join(Transaction_.issues, JoinType.LEFT).get(Issue_.id))
            );
        }
        return specification;
    }
}
