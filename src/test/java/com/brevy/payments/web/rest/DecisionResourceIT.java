package com.brevy.payments.web.rest;

import static com.brevy.payments.domain.DecisionAsserts.*;
import static com.brevy.payments.web.rest.TestUtil.createUpdateProxyForBean;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.brevy.payments.IntegrationTest;
import com.brevy.payments.domain.Decision;
import com.brevy.payments.domain.enumeration.DecisionSource;
import com.brevy.payments.domain.enumeration.RecommendationAction;
import com.brevy.payments.domain.enumeration.TakenAction;
import com.brevy.payments.repository.DecisionRepository;
import com.brevy.payments.service.dto.DecisionDTO;
import com.brevy.payments.service.mapper.DecisionMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Integration tests for the {@link DecisionResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class DecisionResourceIT {

    private static final DecisionSource DEFAULT_DECISION_SOURCE = DecisionSource.AI;
    private static final DecisionSource UPDATED_DECISION_SOURCE = DecisionSource.HUMAN;

    private static final TakenAction DEFAULT_FINAL_ACTION = TakenAction.RETRY_PAYMENT;
    private static final TakenAction UPDATED_FINAL_ACTION = TakenAction.MODIFY_PLAN;

    private static final RecommendationAction DEFAULT_ORIGINAL_AI_RECOMMENDATION = RecommendationAction.AUTO_RESOLVE;
    private static final RecommendationAction UPDATED_ORIGINAL_AI_RECOMMENDATION = RecommendationAction.HUMAN_REVIEW;

    private static final Double DEFAULT_ORIGINAL_AI_CONFIDENCE = 1D;
    private static final Double UPDATED_ORIGINAL_AI_CONFIDENCE = 2D;

    private static final String DEFAULT_REASONING = "AAAAAAAAAA";
    private static final String UPDATED_REASONING = "BBBBBBBBBB";

    private static final Boolean DEFAULT_IS_HUMAN_OVERRIDE = false;
    private static final Boolean UPDATED_IS_HUMAN_OVERRIDE = true;

    private static final Instant DEFAULT_DECIDED_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_DECIDED_AT = Instant.now().truncatedTo(ChronoUnit.MILLIS);

    private static final String ENTITY_API_URL = "/api/decisions";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static Random random = new Random();
    private static AtomicLong longCount = new AtomicLong(random.nextInt() + (2L * Integer.MAX_VALUE));

    @Autowired
    private ObjectMapper om;

    @Autowired
    private DecisionRepository decisionRepository;

    @Autowired
    private DecisionMapper decisionMapper;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restDecisionMockMvc;

    private Decision decision;

    private Decision insertedDecision;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Decision createEntity() {
        return new Decision()
            .decisionSource(DEFAULT_DECISION_SOURCE)
            .finalAction(DEFAULT_FINAL_ACTION)
            .originalAiRecommendation(DEFAULT_ORIGINAL_AI_RECOMMENDATION)
            .originalAiConfidence(DEFAULT_ORIGINAL_AI_CONFIDENCE)
            .reasoning(DEFAULT_REASONING)
            .isHumanOverride(DEFAULT_IS_HUMAN_OVERRIDE)
            .decidedAt(DEFAULT_DECIDED_AT);
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Decision createUpdatedEntity() {
        return new Decision()
            .decisionSource(UPDATED_DECISION_SOURCE)
            .finalAction(UPDATED_FINAL_ACTION)
            .originalAiRecommendation(UPDATED_ORIGINAL_AI_RECOMMENDATION)
            .originalAiConfidence(UPDATED_ORIGINAL_AI_CONFIDENCE)
            .reasoning(UPDATED_REASONING)
            .isHumanOverride(UPDATED_IS_HUMAN_OVERRIDE)
            .decidedAt(UPDATED_DECIDED_AT);
    }

    @BeforeEach
    void initTest() {
        decision = createEntity();
    }

    @AfterEach
    void cleanup() {
        if (insertedDecision != null) {
            decisionRepository.delete(insertedDecision);
            insertedDecision = null;
        }
    }

    @Test
    @Transactional
    void createDecision() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the Decision
        DecisionDTO decisionDTO = decisionMapper.toDto(decision);
        var returnedDecisionDTO = om.readValue(
            restDecisionMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(decisionDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            DecisionDTO.class
        );

        // Validate the Decision in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedDecision = decisionMapper.toEntity(returnedDecisionDTO);
        assertDecisionUpdatableFieldsEquals(returnedDecision, getPersistedDecision(returnedDecision));

        insertedDecision = returnedDecision;
    }

    @Test
    @Transactional
    void createDecisionWithExistingId() throws Exception {
        // Create the Decision with an existing ID
        decision.setId(1L);
        DecisionDTO decisionDTO = decisionMapper.toDto(decision);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restDecisionMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(decisionDTO)))
            .andExpect(status().isBadRequest());

        // Validate the Decision in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkDecisionSourceIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        decision.setDecisionSource(null);

        // Create the Decision, which fails.
        DecisionDTO decisionDTO = decisionMapper.toDto(decision);

        restDecisionMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(decisionDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkFinalActionIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        decision.setFinalAction(null);

        // Create the Decision, which fails.
        DecisionDTO decisionDTO = decisionMapper.toDto(decision);

        restDecisionMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(decisionDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllDecisions() throws Exception {
        // Initialize the database
        insertedDecision = decisionRepository.saveAndFlush(decision);

        // Get all the decisionList
        restDecisionMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(decision.getId().intValue())))
            .andExpect(jsonPath("$.[*].decisionSource").value(hasItem(DEFAULT_DECISION_SOURCE.toString())))
            .andExpect(jsonPath("$.[*].finalAction").value(hasItem(DEFAULT_FINAL_ACTION.toString())))
            .andExpect(jsonPath("$.[*].originalAiRecommendation").value(hasItem(DEFAULT_ORIGINAL_AI_RECOMMENDATION.toString())))
            .andExpect(jsonPath("$.[*].originalAiConfidence").value(hasItem(DEFAULT_ORIGINAL_AI_CONFIDENCE)))
            .andExpect(jsonPath("$.[*].reasoning").value(hasItem(DEFAULT_REASONING)))
            .andExpect(jsonPath("$.[*].isHumanOverride").value(hasItem(DEFAULT_IS_HUMAN_OVERRIDE)))
            .andExpect(jsonPath("$.[*].decidedAt").value(hasItem(DEFAULT_DECIDED_AT.toString())));
    }

    @Test
    @Transactional
    void getDecision() throws Exception {
        // Initialize the database
        insertedDecision = decisionRepository.saveAndFlush(decision);

        // Get the decision
        restDecisionMockMvc
            .perform(get(ENTITY_API_URL_ID, decision.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(decision.getId().intValue()))
            .andExpect(jsonPath("$.decisionSource").value(DEFAULT_DECISION_SOURCE.toString()))
            .andExpect(jsonPath("$.finalAction").value(DEFAULT_FINAL_ACTION.toString()))
            .andExpect(jsonPath("$.originalAiRecommendation").value(DEFAULT_ORIGINAL_AI_RECOMMENDATION.toString()))
            .andExpect(jsonPath("$.originalAiConfidence").value(DEFAULT_ORIGINAL_AI_CONFIDENCE))
            .andExpect(jsonPath("$.reasoning").value(DEFAULT_REASONING))
            .andExpect(jsonPath("$.isHumanOverride").value(DEFAULT_IS_HUMAN_OVERRIDE))
            .andExpect(jsonPath("$.decidedAt").value(DEFAULT_DECIDED_AT.toString()));
    }

    @Test
    @Transactional
    void getNonExistingDecision() throws Exception {
        // Get the decision
        restDecisionMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingDecision() throws Exception {
        // Initialize the database
        insertedDecision = decisionRepository.saveAndFlush(decision);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the decision
        Decision updatedDecision = decisionRepository.findById(decision.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedDecision are not directly saved in db
        em.detach(updatedDecision);
        updatedDecision
            .decisionSource(UPDATED_DECISION_SOURCE)
            .finalAction(UPDATED_FINAL_ACTION)
            .originalAiRecommendation(UPDATED_ORIGINAL_AI_RECOMMENDATION)
            .originalAiConfidence(UPDATED_ORIGINAL_AI_CONFIDENCE)
            .reasoning(UPDATED_REASONING)
            .isHumanOverride(UPDATED_IS_HUMAN_OVERRIDE)
            .decidedAt(UPDATED_DECIDED_AT);
        DecisionDTO decisionDTO = decisionMapper.toDto(updatedDecision);

        restDecisionMockMvc
            .perform(
                put(ENTITY_API_URL_ID, decisionDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(decisionDTO))
            )
            .andExpect(status().isOk());

        // Validate the Decision in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedDecisionToMatchAllProperties(updatedDecision);
    }

    @Test
    @Transactional
    void putNonExistingDecision() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        decision.setId(longCount.incrementAndGet());

        // Create the Decision
        DecisionDTO decisionDTO = decisionMapper.toDto(decision);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restDecisionMockMvc
            .perform(
                put(ENTITY_API_URL_ID, decisionDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(decisionDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Decision in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchDecision() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        decision.setId(longCount.incrementAndGet());

        // Create the Decision
        DecisionDTO decisionDTO = decisionMapper.toDto(decision);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restDecisionMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(decisionDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Decision in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamDecision() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        decision.setId(longCount.incrementAndGet());

        // Create the Decision
        DecisionDTO decisionDTO = decisionMapper.toDto(decision);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restDecisionMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(decisionDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Decision in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateDecisionWithPatch() throws Exception {
        // Initialize the database
        insertedDecision = decisionRepository.saveAndFlush(decision);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the decision using partial update
        Decision partialUpdatedDecision = new Decision();
        partialUpdatedDecision.setId(decision.getId());

        partialUpdatedDecision.decisionSource(UPDATED_DECISION_SOURCE).reasoning(UPDATED_REASONING).decidedAt(UPDATED_DECIDED_AT);

        restDecisionMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedDecision.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedDecision))
            )
            .andExpect(status().isOk());

        // Validate the Decision in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertDecisionUpdatableFieldsEquals(createUpdateProxyForBean(partialUpdatedDecision, decision), getPersistedDecision(decision));
    }

    @Test
    @Transactional
    void fullUpdateDecisionWithPatch() throws Exception {
        // Initialize the database
        insertedDecision = decisionRepository.saveAndFlush(decision);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the decision using partial update
        Decision partialUpdatedDecision = new Decision();
        partialUpdatedDecision.setId(decision.getId());

        partialUpdatedDecision
            .decisionSource(UPDATED_DECISION_SOURCE)
            .finalAction(UPDATED_FINAL_ACTION)
            .originalAiRecommendation(UPDATED_ORIGINAL_AI_RECOMMENDATION)
            .originalAiConfidence(UPDATED_ORIGINAL_AI_CONFIDENCE)
            .reasoning(UPDATED_REASONING)
            .isHumanOverride(UPDATED_IS_HUMAN_OVERRIDE)
            .decidedAt(UPDATED_DECIDED_AT);

        restDecisionMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedDecision.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedDecision))
            )
            .andExpect(status().isOk());

        // Validate the Decision in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertDecisionUpdatableFieldsEquals(partialUpdatedDecision, getPersistedDecision(partialUpdatedDecision));
    }

    @Test
    @Transactional
    void patchNonExistingDecision() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        decision.setId(longCount.incrementAndGet());

        // Create the Decision
        DecisionDTO decisionDTO = decisionMapper.toDto(decision);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restDecisionMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, decisionDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(decisionDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Decision in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchDecision() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        decision.setId(longCount.incrementAndGet());

        // Create the Decision
        DecisionDTO decisionDTO = decisionMapper.toDto(decision);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restDecisionMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(decisionDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Decision in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamDecision() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        decision.setId(longCount.incrementAndGet());

        // Create the Decision
        DecisionDTO decisionDTO = decisionMapper.toDto(decision);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restDecisionMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(decisionDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Decision in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteDecision() throws Exception {
        // Initialize the database
        insertedDecision = decisionRepository.saveAndFlush(decision);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the decision
        restDecisionMockMvc
            .perform(delete(ENTITY_API_URL_ID, decision.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return decisionRepository.count();
    }

    protected void assertIncrementedRepositoryCount(long countBefore) {
        assertThat(countBefore + 1).isEqualTo(getRepositoryCount());
    }

    protected void assertDecrementedRepositoryCount(long countBefore) {
        assertThat(countBefore - 1).isEqualTo(getRepositoryCount());
    }

    protected void assertSameRepositoryCount(long countBefore) {
        assertThat(countBefore).isEqualTo(getRepositoryCount());
    }

    protected Decision getPersistedDecision(Decision decision) {
        return decisionRepository.findById(decision.getId()).orElseThrow();
    }

    protected void assertPersistedDecisionToMatchAllProperties(Decision expectedDecision) {
        assertDecisionAllPropertiesEquals(expectedDecision, getPersistedDecision(expectedDecision));
    }

    protected void assertPersistedDecisionToMatchUpdatableProperties(Decision expectedDecision) {
        assertDecisionAllUpdatablePropertiesEquals(expectedDecision, getPersistedDecision(expectedDecision));
    }
}
