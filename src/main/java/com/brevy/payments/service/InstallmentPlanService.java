package com.brevy.payments.service;

import com.brevy.payments.service.dto.InstallmentPlanDTO;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Service Interface for managing {@link com.brevy.payments.domain.InstallmentPlan}.
 */
public interface InstallmentPlanService {
    /**
     * Save a installmentPlan.
     *
     * @param installmentPlanDTO the entity to save.
     * @return the persisted entity.
     */
    InstallmentPlanDTO save(InstallmentPlanDTO installmentPlanDTO);

    /**
     * Updates a installmentPlan.
     *
     * @param installmentPlanDTO the entity to update.
     * @return the persisted entity.
     */
    InstallmentPlanDTO update(InstallmentPlanDTO installmentPlanDTO);

    /**
     * Partially updates a installmentPlan.
     *
     * @param installmentPlanDTO the entity to update partially.
     * @return the persisted entity.
     */
    Optional<InstallmentPlanDTO> partialUpdate(InstallmentPlanDTO installmentPlanDTO);

    /**
     * Get all the installmentPlans.
     *
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    Page<InstallmentPlanDTO> findAll(Pageable pageable);

    /**
     * Get all the InstallmentPlanDTO where Transaction is {@code null}.
     *
     * @return the {@link List} of entities.
     */
    List<InstallmentPlanDTO> findAllWhereTransactionIsNull();

    /**
     * Get the "id" installmentPlan.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    Optional<InstallmentPlanDTO> findOne(Long id);

    /**
     * Delete the "id" installmentPlan.
     *
     * @param id the id of the entity.
     */
    void delete(Long id);
}
