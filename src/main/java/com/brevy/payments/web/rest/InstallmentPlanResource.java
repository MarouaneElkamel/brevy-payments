package com.brevy.payments.web.rest;

import com.brevy.payments.repository.InstallmentPlanRepository;
import com.brevy.payments.service.InstallmentPlanService;
import com.brevy.payments.service.dto.InstallmentPlanDTO;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tech.jhipster.web.util.HeaderUtil;
import tech.jhipster.web.util.PaginationUtil;
import tech.jhipster.web.util.ResponseUtil;

/**
 * REST controller for managing {@link com.brevy.payments.domain.InstallmentPlan}.
 */
@RestController
@RequestMapping("/api/installment-plans")
public class InstallmentPlanResource {

    private static final Logger LOG = LoggerFactory.getLogger(InstallmentPlanResource.class);

    private static final String ENTITY_NAME = "installmentPlan";

    @Value("${jhipster.clientApp.name:brevypayments}")
    private String applicationName;

    private final InstallmentPlanService installmentPlanService;

    private final InstallmentPlanRepository installmentPlanRepository;

    public InstallmentPlanResource(InstallmentPlanService installmentPlanService, InstallmentPlanRepository installmentPlanRepository) {
        this.installmentPlanService = installmentPlanService;
        this.installmentPlanRepository = installmentPlanRepository;
    }

    /**
     * {@code POST  /installment-plans} : Create a new installmentPlan.
     *
     * @param installmentPlanDTO the installmentPlanDTO to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new installmentPlanDTO, or with status {@code 400 (Bad Request)} if the installmentPlan has already an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<InstallmentPlanDTO> createInstallmentPlan(@RequestBody InstallmentPlanDTO installmentPlanDTO)
        throws URISyntaxException {
        LOG.debug("REST request to save InstallmentPlan : {}", installmentPlanDTO);
        if (installmentPlanDTO.getId() != null) {
            throw new BadRequestAlertException("A new installmentPlan cannot already have an ID", ENTITY_NAME, "idexists");
        }
        installmentPlanDTO = installmentPlanService.save(installmentPlanDTO);
        return ResponseEntity.created(new URI("/api/installment-plans/" + installmentPlanDTO.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, false, ENTITY_NAME, installmentPlanDTO.getId().toString()))
            .body(installmentPlanDTO);
    }

    /**
     * {@code PUT  /installment-plans/:id} : Updates an existing installmentPlan.
     *
     * @param id the id of the installmentPlanDTO to save.
     * @param installmentPlanDTO the installmentPlanDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated installmentPlanDTO,
     * or with status {@code 400 (Bad Request)} if the installmentPlanDTO is not valid,
     * or with status {@code 500 (Internal Server Error)} if the installmentPlanDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<InstallmentPlanDTO> updateInstallmentPlan(
        @PathVariable(value = "id", required = false) final Long id,
        @RequestBody InstallmentPlanDTO installmentPlanDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to update InstallmentPlan : {}, {}", id, installmentPlanDTO);
        if (installmentPlanDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, installmentPlanDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!installmentPlanRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        installmentPlanDTO = installmentPlanService.update(installmentPlanDTO);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, false, ENTITY_NAME, installmentPlanDTO.getId().toString()))
            .body(installmentPlanDTO);
    }

    /**
     * {@code PATCH  /installment-plans/:id} : Partial updates given fields of an existing installmentPlan, field will ignore if it is null
     *
     * @param id the id of the installmentPlanDTO to save.
     * @param installmentPlanDTO the installmentPlanDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated installmentPlanDTO,
     * or with status {@code 400 (Bad Request)} if the installmentPlanDTO is not valid,
     * or with status {@code 404 (Not Found)} if the installmentPlanDTO is not found,
     * or with status {@code 500 (Internal Server Error)} if the installmentPlanDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<InstallmentPlanDTO> partialUpdateInstallmentPlan(
        @PathVariable(value = "id", required = false) final Long id,
        @RequestBody InstallmentPlanDTO installmentPlanDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to partial update InstallmentPlan partially : {}, {}", id, installmentPlanDTO);
        if (installmentPlanDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, installmentPlanDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!installmentPlanRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<InstallmentPlanDTO> result = installmentPlanService.partialUpdate(installmentPlanDTO);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, false, ENTITY_NAME, installmentPlanDTO.getId().toString())
        );
    }

    /**
     * {@code GET  /installment-plans} : get all the installmentPlans.
     *
     * @param pageable the pagination information.
     * @param filter the filter of the request.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of installmentPlans in body.
     */
    @GetMapping("")
    public ResponseEntity<List<InstallmentPlanDTO>> getAllInstallmentPlans(
        @org.springdoc.core.annotations.ParameterObject Pageable pageable,
        @RequestParam(name = "filter", required = false) String filter
    ) {
        if ("transaction-is-null".equals(filter)) {
            LOG.debug("REST request to get all InstallmentPlans where transaction is null");
            return new ResponseEntity<>(installmentPlanService.findAllWhereTransactionIsNull(), HttpStatus.OK);
        }
        LOG.debug("REST request to get a page of InstallmentPlans");
        Page<InstallmentPlanDTO> page = installmentPlanService.findAll(pageable);
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }

    /**
     * {@code GET  /installment-plans/:id} : get the "id" installmentPlan.
     *
     * @param id the id of the installmentPlanDTO to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the installmentPlanDTO, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<InstallmentPlanDTO> getInstallmentPlan(@PathVariable("id") Long id) {
        LOG.debug("REST request to get InstallmentPlan : {}", id);
        Optional<InstallmentPlanDTO> installmentPlanDTO = installmentPlanService.findOne(id);
        return ResponseUtil.wrapOrNotFound(installmentPlanDTO);
    }

    /**
     * {@code DELETE  /installment-plans/:id} : delete the "id" installmentPlan.
     *
     * @param id the id of the installmentPlanDTO to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInstallmentPlan(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete InstallmentPlan : {}", id);
        installmentPlanService.delete(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, false, ENTITY_NAME, id.toString()))
            .build();
    }
}
