package com.brevy.payments.web.rest;

import com.brevy.payments.repository.StatusHistoryRepository;
import com.brevy.payments.service.StatusHistoryService;
import com.brevy.payments.service.dto.StatusHistoryDTO;
import com.brevy.payments.web.rest.errors.BadRequestAlertException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tech.jhipster.web.util.HeaderUtil;
import tech.jhipster.web.util.PaginationUtil;
import tech.jhipster.web.util.ResponseUtil;

/**
 * REST controller for managing {@link com.brevy.payments.domain.StatusHistory}.
 */
@RestController
@RequestMapping("/api/status-histories")
public class StatusHistoryResource {

    private static final Logger LOG = LoggerFactory.getLogger(StatusHistoryResource.class);

    private static final String ENTITY_NAME = "statusHistory";

    @Value("${jhipster.clientApp.name:brevypayments}")
    private String applicationName;

    private final StatusHistoryService statusHistoryService;

    private final StatusHistoryRepository statusHistoryRepository;

    public StatusHistoryResource(StatusHistoryService statusHistoryService, StatusHistoryRepository statusHistoryRepository) {
        this.statusHistoryService = statusHistoryService;
        this.statusHistoryRepository = statusHistoryRepository;
    }

    /**
     * {@code POST  /status-histories} : Create a new statusHistory.
     *
     * @param statusHistoryDTO the statusHistoryDTO to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new statusHistoryDTO, or with status {@code 400 (Bad Request)} if the statusHistory has already an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<StatusHistoryDTO> createStatusHistory(@RequestBody StatusHistoryDTO statusHistoryDTO) throws URISyntaxException {
        LOG.debug("REST request to save StatusHistory : {}", statusHistoryDTO);
        if (statusHistoryDTO.getId() != null) {
            throw new BadRequestAlertException("A new statusHistory cannot already have an ID", ENTITY_NAME, "idexists");
        }
        statusHistoryDTO = statusHistoryService.save(statusHistoryDTO);
        return ResponseEntity.created(new URI("/api/status-histories/" + statusHistoryDTO.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, false, ENTITY_NAME, statusHistoryDTO.getId().toString()))
            .body(statusHistoryDTO);
    }

    /**
     * {@code PUT  /status-histories/:id} : Updates an existing statusHistory.
     *
     * @param id the id of the statusHistoryDTO to save.
     * @param statusHistoryDTO the statusHistoryDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated statusHistoryDTO,
     * or with status {@code 400 (Bad Request)} if the statusHistoryDTO is not valid,
     * or with status {@code 500 (Internal Server Error)} if the statusHistoryDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<StatusHistoryDTO> updateStatusHistory(
        @PathVariable(value = "id", required = false) final Long id,
        @RequestBody StatusHistoryDTO statusHistoryDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to update StatusHistory : {}, {}", id, statusHistoryDTO);
        if (statusHistoryDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, statusHistoryDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!statusHistoryRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        statusHistoryDTO = statusHistoryService.update(statusHistoryDTO);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, false, ENTITY_NAME, statusHistoryDTO.getId().toString()))
            .body(statusHistoryDTO);
    }

    /**
     * {@code PATCH  /status-histories/:id} : Partial updates given fields of an existing statusHistory, field will ignore if it is null
     *
     * @param id the id of the statusHistoryDTO to save.
     * @param statusHistoryDTO the statusHistoryDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated statusHistoryDTO,
     * or with status {@code 400 (Bad Request)} if the statusHistoryDTO is not valid,
     * or with status {@code 404 (Not Found)} if the statusHistoryDTO is not found,
     * or with status {@code 500 (Internal Server Error)} if the statusHistoryDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<StatusHistoryDTO> partialUpdateStatusHistory(
        @PathVariable(value = "id", required = false) final Long id,
        @RequestBody StatusHistoryDTO statusHistoryDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to partial update StatusHistory partially : {}, {}", id, statusHistoryDTO);
        if (statusHistoryDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, statusHistoryDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!statusHistoryRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<StatusHistoryDTO> result = statusHistoryService.partialUpdate(statusHistoryDTO);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, false, ENTITY_NAME, statusHistoryDTO.getId().toString())
        );
    }

    /**
     * {@code GET  /status-histories} : get all the statusHistories.
     *
     * @param pageable the pagination information.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of statusHistories in body.
     */
    @GetMapping("")
    public ResponseEntity<List<StatusHistoryDTO>> getAllStatusHistories(@org.springdoc.core.annotations.ParameterObject Pageable pageable) {
        LOG.debug("REST request to get a page of StatusHistories");
        Page<StatusHistoryDTO> page = statusHistoryService.findAll(pageable);
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }

    /**
     * {@code GET  /status-histories/:id} : get the "id" statusHistory.
     *
     * @param id the id of the statusHistoryDTO to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the statusHistoryDTO, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<StatusHistoryDTO> getStatusHistory(@PathVariable("id") Long id) {
        LOG.debug("REST request to get StatusHistory : {}", id);
        Optional<StatusHistoryDTO> statusHistoryDTO = statusHistoryService.findOne(id);
        return ResponseUtil.wrapOrNotFound(statusHistoryDTO);
    }

    /**
     * {@code DELETE  /status-histories/:id} : delete the "id" statusHistory.
     *
     * @param id the id of the statusHistoryDTO to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStatusHistory(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete StatusHistory : {}", id);
        statusHistoryService.delete(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, false, ENTITY_NAME, id.toString()))
            .build();
    }
}
