package com.brevy.payments.service;

import com.brevy.payments.service.dto.SubscriptionDTO;
import java.util.List;
import java.util.Optional;

/**
 * Service Interface for managing {@link com.brevy.payments.domain.Subscription}.
 */
public interface SubscriptionService {
    /**
     * Save a subscription.
     *
     * @param subscriptionDTO the entity to save.
     * @return the persisted entity.
     */
    SubscriptionDTO save(SubscriptionDTO subscriptionDTO);

    /**
     * Updates a subscription.
     *
     * @param subscriptionDTO the entity to update.
     * @return the persisted entity.
     */
    SubscriptionDTO update(SubscriptionDTO subscriptionDTO);

    /**
     * Partially updates a subscription.
     *
     * @param subscriptionDTO the entity to update partially.
     * @return the persisted entity.
     */
    Optional<SubscriptionDTO> partialUpdate(SubscriptionDTO subscriptionDTO);

    /**
     * Get all the SubscriptionDTO where Transaction is {@code null}.
     *
     * @return the {@link List} of entities.
     */
    List<SubscriptionDTO> findAllWhereTransactionIsNull();

    /**
     * Get the "id" subscription.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    Optional<SubscriptionDTO> findOne(Long id);

    /**
     * Delete the "id" subscription.
     *
     * @param id the id of the entity.
     */
    void delete(Long id);
}
