package com.brevy.payments.web.rest;

import com.brevy.payments.domain.Decision;
import com.brevy.payments.repository.IssueRepository;
import com.brevy.payments.service.HumanReviewService;
import com.brevy.payments.service.IssueQueryService;
import com.brevy.payments.service.IssueService;
import com.brevy.payments.service.PaymentIssueKafkaPublisher;
import com.brevy.payments.service.criteria.IssueCriteria;
import com.brevy.payments.service.dto.HumanReviewDecisionDTO;
import com.brevy.payments.service.dto.IssueDTO;
import com.brevy.payments.web.rest.errors.BadRequestAlertException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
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
 * REST controller for managing {@link com.brevy.payments.domain.Issue}.
 */
@RestController
@RequestMapping("/api/issues")
public class IssueResource {

    private static final Logger LOG = LoggerFactory.getLogger(IssueResource.class);

    private static final String ENTITY_NAME = "issue";

    @Value("${jhipster.clientApp.name:brevypayments}")
    private String applicationName;

    private final IssueService issueService;

    private final IssueRepository issueRepository;

    private final IssueQueryService issueQueryService;

    private final PaymentIssueKafkaPublisher kafkaPublisher;

    private final HumanReviewService humanReviewService;

    public IssueResource(
        IssueService issueService,
        IssueRepository issueRepository,
        IssueQueryService issueQueryService,
        PaymentIssueKafkaPublisher kafkaPublisher,
        HumanReviewService humanReviewService
    ) {
        this.issueService = issueService;
        this.issueRepository = issueRepository;
        this.issueQueryService = issueQueryService;
        this.kafkaPublisher = kafkaPublisher;
        this.humanReviewService = humanReviewService;
    }

    /**
     * {@code POST  /issues} : Create a new issue.
     *
     * @param issueDTO the issueDTO to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new issueDTO, or with status {@code 400 (Bad Request)} if the issue has already an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<IssueDTO> createIssue(@Valid @RequestBody IssueDTO issueDTO) throws URISyntaxException {
        LOG.debug("REST request to save Issue : {}", issueDTO);
        if (issueDTO.getId() != null) {
            throw new BadRequestAlertException("A new issue cannot already have an ID", ENTITY_NAME, "idexists");
        }
        issueDTO = issueService.save(issueDTO);

        // Publish issue creation event to Kafka for payment agent processing
        try {
            kafkaPublisher.publishIssueCreated(issueDTO.getId());
            LOG.info("Published ISSUE_CREATED event to Kafka for issue ID: {}", issueDTO.getId());
        } catch (Exception e) {
            LOG.error("Failed to publish issue to Kafka, issue ID: {}", issueDTO.getId(), e);
            // Continue - issue is saved, Kafka notification is best-effort
        }

        return ResponseEntity.created(new URI("/api/issues/" + issueDTO.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, false, ENTITY_NAME, issueDTO.getId().toString()))
            .body(issueDTO);
    }

    /**
     * {@code PUT  /issues/:id} : Updates an existing issue.
     *
     * @param id the id of the issueDTO to save.
     * @param issueDTO the issueDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated issueDTO,
     * or with status {@code 400 (Bad Request)} if the issueDTO is not valid,
     * or with status {@code 500 (Internal Server Error)} if the issueDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<IssueDTO> updateIssue(
        @PathVariable(value = "id", required = false) final Long id,
        @Valid @RequestBody IssueDTO issueDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to update Issue : {}, {}", id, issueDTO);
        if (issueDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, issueDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!issueRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        issueDTO = issueService.update(issueDTO);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, false, ENTITY_NAME, issueDTO.getId().toString()))
            .body(issueDTO);
    }

    /**
     * {@code PATCH  /issues/:id} : Partial updates given fields of an existing issue, field will ignore if it is null
     *
     * @param id the id of the issueDTO to save.
     * @param issueDTO the issueDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated issueDTO,
     * or with status {@code 400 (Bad Request)} if the issueDTO is not valid,
     * or with status {@code 404 (Not Found)} if the issueDTO is not found,
     * or with status {@code 500 (Internal Server Error)} if the issueDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<IssueDTO> partialUpdateIssue(
        @PathVariable(value = "id", required = false) final Long id,
        @NotNull @RequestBody IssueDTO issueDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to partial update Issue partially : {}, {}", id, issueDTO);
        if (issueDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, issueDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!issueRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<IssueDTO> result = issueService.partialUpdate(issueDTO);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, false, ENTITY_NAME, issueDTO.getId().toString())
        );
    }

    /**
     * {@code GET  /issues} : get all the issues.
     *
     * @param pageable the pagination information.
     * @param criteria the criteria which the requested entities should match.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of issues in body.
     */
    @GetMapping("")
    public ResponseEntity<List<IssueDTO>> getAllIssues(
        IssueCriteria criteria,
        @org.springdoc.core.annotations.ParameterObject Pageable pageable
    ) {
        LOG.debug("REST request to get Issues by criteria: {}", criteria);

        Page<IssueDTO> page = issueQueryService.findByCriteria(criteria, pageable);
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }

    /**
     * {@code GET  /issues/count} : count all the issues.
     *
     * @param criteria the criteria which the requested entities should match.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the count in body.
     */
    @GetMapping("/count")
    public ResponseEntity<Long> countIssues(IssueCriteria criteria) {
        LOG.debug("REST request to count Issues by criteria: {}", criteria);
        return ResponseEntity.ok().body(issueQueryService.countByCriteria(criteria));
    }

    /**
     * {@code GET  /issues/:id} : get the "id" issue.
     *
     * @param id the id of the issueDTO to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the issueDTO, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<IssueDTO> getIssue(@PathVariable("id") Long id) {
        LOG.debug("REST request to get Issue : {}", id);
        Optional<IssueDTO> issueDTO = issueService.findOne(id);
        return ResponseUtil.wrapOrNotFound(issueDTO);
    }

    /**
     * {@code DELETE  /issues/:id} : delete the "id" issue.
     *
     * @param id the id of the issueDTO to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteIssue(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete Issue : {}", id);
        issueService.delete(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, false, ENTITY_NAME, id.toString()))
            .build();
    }

    /**
     * {@code POST  /issues/:id/publish-to-kafka} : Publish an issue to Kafka for AI agent processing.
     *
     * @param id the id of the issue to publish to Kafka.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)}.
     */
    @PostMapping("/{id}/publish-to-kafka")
    public ResponseEntity<Void> publishToKafka(@PathVariable("id") Long id) {
        LOG.debug("REST request to publish Issue to Kafka : {}", id);

        if (!issueRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        kafkaPublisher.publishIssueCreated(id);

        return ResponseEntity.ok()
            .headers(HeaderUtil.createAlert(applicationName, "Issue published to Kafka for AI agent processing", id.toString()))
            .build();
    }

    /**
     * {@code POST  /issues/:id/review} : Submit a human review decision for an issue.
     *
     * @param id the id of the issue being reviewed.
     * @param reviewDecision the human review decision.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the decision in the body.
     */
    @PostMapping("/{id}/review")
    public ResponseEntity<Decision> submitReview(@PathVariable("id") Long id, @Valid @RequestBody HumanReviewDecisionDTO reviewDecision) {
        LOG.debug("REST request to submit review for Issue : {}, decision: {}", id, reviewDecision);

        Decision decision = humanReviewService.submitReview(id, reviewDecision);

        return ResponseEntity.ok()
            .headers(HeaderUtil.createAlert(applicationName, "Human review submitted successfully", id.toString()))
            .body(decision);
    }
}
