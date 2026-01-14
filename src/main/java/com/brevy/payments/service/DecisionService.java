package com.brevy.payments.service;

import com.brevy.payments.service.dto.DecisionDTO;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Service Interface for managing {@link com.brevy.payments.domain.Decision}.
 */
public interface DecisionService {
    /**
     * Save a decision.
     *
     * @param decisionDTO the entity to save.
     * @return the persisted entity.
     */
    DecisionDTO save(DecisionDTO decisionDTO);

    /**
     * Updates a decision.
     *
     * @param decisionDTO the entity to update.
     * @return the persisted entity.
     */
    DecisionDTO update(DecisionDTO decisionDTO);

    /**
     * Partially updates a decision.
     *
     * @param decisionDTO the entity to update partially.
     * @return the persisted entity.
     */
    Optional<DecisionDTO> partialUpdate(DecisionDTO decisionDTO);

    /**
     * Get all the decisions.
     *
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    Page<DecisionDTO> findAll(Pageable pageable);

    /**
     * Get all the DecisionDTO where Issue is {@code null}.
     *
     * @return the {@link List} of entities.
     */
    List<DecisionDTO> findAllWhereIssueIsNull();

    /**
     * Get the "id" decision.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    Optional<DecisionDTO> findOne(Long id);

    /**
     * Delete the "id" decision.
     *
     * @param id the id of the entity.
     */
    void delete(Long id);
}
