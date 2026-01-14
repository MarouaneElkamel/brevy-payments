package com.brevy.payments.service;

import com.brevy.payments.service.dto.StatusHistoryDTO;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Service Interface for managing {@link com.brevy.payments.domain.StatusHistory}.
 */
public interface StatusHistoryService {
    /**
     * Save a statusHistory.
     *
     * @param statusHistoryDTO the entity to save.
     * @return the persisted entity.
     */
    StatusHistoryDTO save(StatusHistoryDTO statusHistoryDTO);

    /**
     * Updates a statusHistory.
     *
     * @param statusHistoryDTO the entity to update.
     * @return the persisted entity.
     */
    StatusHistoryDTO update(StatusHistoryDTO statusHistoryDTO);

    /**
     * Partially updates a statusHistory.
     *
     * @param statusHistoryDTO the entity to update partially.
     * @return the persisted entity.
     */
    Optional<StatusHistoryDTO> partialUpdate(StatusHistoryDTO statusHistoryDTO);

    /**
     * Get all the statusHistories.
     *
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    Page<StatusHistoryDTO> findAll(Pageable pageable);

    /**
     * Get the "id" statusHistory.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    Optional<StatusHistoryDTO> findOne(Long id);

    /**
     * Delete the "id" statusHistory.
     *
     * @param id the id of the entity.
     */
    void delete(Long id);
}
