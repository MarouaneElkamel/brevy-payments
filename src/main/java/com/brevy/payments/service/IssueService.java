package com.brevy.payments.service;

import com.brevy.payments.service.dto.IssueDTO;
import java.util.Optional;

/**
 * Service Interface for managing {@link com.brevy.payments.domain.Issue}.
 */
public interface IssueService {
    /**
     * Save a issue.
     *
     * @param issueDTO the entity to save.
     * @return the persisted entity.
     */
    IssueDTO save(IssueDTO issueDTO);

    /**
     * Updates a issue.
     *
     * @param issueDTO the entity to update.
     * @return the persisted entity.
     */
    IssueDTO update(IssueDTO issueDTO);

    /**
     * Partially updates a issue.
     *
     * @param issueDTO the entity to update partially.
     * @return the persisted entity.
     */
    Optional<IssueDTO> partialUpdate(IssueDTO issueDTO);

    /**
     * Get the "id" issue.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    Optional<IssueDTO> findOne(Long id);

    /**
     * Delete the "id" issue.
     *
     * @param id the id of the entity.
     */
    void delete(Long id);
}
