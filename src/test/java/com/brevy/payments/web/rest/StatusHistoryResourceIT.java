package com.brevy.payments.web.rest;

import static com.brevy.payments.domain.StatusHistoryAsserts.*;
import static com.brevy.payments.web.rest.TestUtil.createUpdateProxyForBean;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.brevy.payments.IntegrationTest;
import com.brevy.payments.domain.StatusHistory;
import com.brevy.payments.domain.enumeration.IssueStatus;
import com.brevy.payments.domain.enumeration.IssueStatus;
import com.brevy.payments.repository.StatusHistoryRepository;
import com.brevy.payments.service.dto.StatusHistoryDTO;
import com.brevy.payments.service.mapper.StatusHistoryMapper;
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
 * Integration tests for the {@link StatusHistoryResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class StatusHistoryResourceIT {

    private static final IssueStatus DEFAULT_PREVIOUS_STATUS = IssueStatus.PENDING;
    private static final IssueStatus UPDATED_PREVIOUS_STATUS = IssueStatus.PROCESSING;

    private static final IssueStatus DEFAULT_NEW_STATUS = IssueStatus.PENDING;
    private static final IssueStatus UPDATED_NEW_STATUS = IssueStatus.PROCESSING;

    private static final Instant DEFAULT_CHANGED_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_CHANGED_AT = Instant.now().truncatedTo(ChronoUnit.MILLIS);

    private static final String DEFAULT_TRANSITION_NOTE = "AAAAAAAAAA";
    private static final String UPDATED_TRANSITION_NOTE = "BBBBBBBBBB";

    private static final String ENTITY_API_URL = "/api/status-histories";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static Random random = new Random();
    private static AtomicLong longCount = new AtomicLong(random.nextInt() + (2L * Integer.MAX_VALUE));

    @Autowired
    private ObjectMapper om;

    @Autowired
    private StatusHistoryRepository statusHistoryRepository;

    @Autowired
    private StatusHistoryMapper statusHistoryMapper;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restStatusHistoryMockMvc;

    private StatusHistory statusHistory;

    private StatusHistory insertedStatusHistory;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static StatusHistory createEntity() {
        return new StatusHistory()
            .previousStatus(DEFAULT_PREVIOUS_STATUS)
            .newStatus(DEFAULT_NEW_STATUS)
            .changedAt(DEFAULT_CHANGED_AT)
            .transitionNote(DEFAULT_TRANSITION_NOTE);
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static StatusHistory createUpdatedEntity() {
        return new StatusHistory()
            .previousStatus(UPDATED_PREVIOUS_STATUS)
            .newStatus(UPDATED_NEW_STATUS)
            .changedAt(UPDATED_CHANGED_AT)
            .transitionNote(UPDATED_TRANSITION_NOTE);
    }

    @BeforeEach
    void initTest() {
        statusHistory = createEntity();
    }

    @AfterEach
    void cleanup() {
        if (insertedStatusHistory != null) {
            statusHistoryRepository.delete(insertedStatusHistory);
            insertedStatusHistory = null;
        }
    }

    @Test
    @Transactional
    void createStatusHistory() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the StatusHistory
        StatusHistoryDTO statusHistoryDTO = statusHistoryMapper.toDto(statusHistory);
        var returnedStatusHistoryDTO = om.readValue(
            restStatusHistoryMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(statusHistoryDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            StatusHistoryDTO.class
        );

        // Validate the StatusHistory in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedStatusHistory = statusHistoryMapper.toEntity(returnedStatusHistoryDTO);
        assertStatusHistoryUpdatableFieldsEquals(returnedStatusHistory, getPersistedStatusHistory(returnedStatusHistory));

        insertedStatusHistory = returnedStatusHistory;
    }

    @Test
    @Transactional
    void createStatusHistoryWithExistingId() throws Exception {
        // Create the StatusHistory with an existing ID
        statusHistory.setId(1L);
        StatusHistoryDTO statusHistoryDTO = statusHistoryMapper.toDto(statusHistory);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restStatusHistoryMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(statusHistoryDTO)))
            .andExpect(status().isBadRequest());

        // Validate the StatusHistory in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void getAllStatusHistories() throws Exception {
        // Initialize the database
        insertedStatusHistory = statusHistoryRepository.saveAndFlush(statusHistory);

        // Get all the statusHistoryList
        restStatusHistoryMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(statusHistory.getId().intValue())))
            .andExpect(jsonPath("$.[*].previousStatus").value(hasItem(DEFAULT_PREVIOUS_STATUS.toString())))
            .andExpect(jsonPath("$.[*].newStatus").value(hasItem(DEFAULT_NEW_STATUS.toString())))
            .andExpect(jsonPath("$.[*].changedAt").value(hasItem(DEFAULT_CHANGED_AT.toString())))
            .andExpect(jsonPath("$.[*].transitionNote").value(hasItem(DEFAULT_TRANSITION_NOTE)));
    }

    @Test
    @Transactional
    void getStatusHistory() throws Exception {
        // Initialize the database
        insertedStatusHistory = statusHistoryRepository.saveAndFlush(statusHistory);

        // Get the statusHistory
        restStatusHistoryMockMvc
            .perform(get(ENTITY_API_URL_ID, statusHistory.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(statusHistory.getId().intValue()))
            .andExpect(jsonPath("$.previousStatus").value(DEFAULT_PREVIOUS_STATUS.toString()))
            .andExpect(jsonPath("$.newStatus").value(DEFAULT_NEW_STATUS.toString()))
            .andExpect(jsonPath("$.changedAt").value(DEFAULT_CHANGED_AT.toString()))
            .andExpect(jsonPath("$.transitionNote").value(DEFAULT_TRANSITION_NOTE));
    }

    @Test
    @Transactional
    void getNonExistingStatusHistory() throws Exception {
        // Get the statusHistory
        restStatusHistoryMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingStatusHistory() throws Exception {
        // Initialize the database
        insertedStatusHistory = statusHistoryRepository.saveAndFlush(statusHistory);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the statusHistory
        StatusHistory updatedStatusHistory = statusHistoryRepository.findById(statusHistory.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedStatusHistory are not directly saved in db
        em.detach(updatedStatusHistory);
        updatedStatusHistory
            .previousStatus(UPDATED_PREVIOUS_STATUS)
            .newStatus(UPDATED_NEW_STATUS)
            .changedAt(UPDATED_CHANGED_AT)
            .transitionNote(UPDATED_TRANSITION_NOTE);
        StatusHistoryDTO statusHistoryDTO = statusHistoryMapper.toDto(updatedStatusHistory);

        restStatusHistoryMockMvc
            .perform(
                put(ENTITY_API_URL_ID, statusHistoryDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(statusHistoryDTO))
            )
            .andExpect(status().isOk());

        // Validate the StatusHistory in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedStatusHistoryToMatchAllProperties(updatedStatusHistory);
    }

    @Test
    @Transactional
    void putNonExistingStatusHistory() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        statusHistory.setId(longCount.incrementAndGet());

        // Create the StatusHistory
        StatusHistoryDTO statusHistoryDTO = statusHistoryMapper.toDto(statusHistory);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restStatusHistoryMockMvc
            .perform(
                put(ENTITY_API_URL_ID, statusHistoryDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(statusHistoryDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the StatusHistory in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchStatusHistory() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        statusHistory.setId(longCount.incrementAndGet());

        // Create the StatusHistory
        StatusHistoryDTO statusHistoryDTO = statusHistoryMapper.toDto(statusHistory);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restStatusHistoryMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(statusHistoryDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the StatusHistory in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamStatusHistory() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        statusHistory.setId(longCount.incrementAndGet());

        // Create the StatusHistory
        StatusHistoryDTO statusHistoryDTO = statusHistoryMapper.toDto(statusHistory);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restStatusHistoryMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(statusHistoryDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the StatusHistory in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateStatusHistoryWithPatch() throws Exception {
        // Initialize the database
        insertedStatusHistory = statusHistoryRepository.saveAndFlush(statusHistory);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the statusHistory using partial update
        StatusHistory partialUpdatedStatusHistory = new StatusHistory();
        partialUpdatedStatusHistory.setId(statusHistory.getId());

        partialUpdatedStatusHistory.previousStatus(UPDATED_PREVIOUS_STATUS).transitionNote(UPDATED_TRANSITION_NOTE);

        restStatusHistoryMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedStatusHistory.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedStatusHistory))
            )
            .andExpect(status().isOk());

        // Validate the StatusHistory in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertStatusHistoryUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedStatusHistory, statusHistory),
            getPersistedStatusHistory(statusHistory)
        );
    }

    @Test
    @Transactional
    void fullUpdateStatusHistoryWithPatch() throws Exception {
        // Initialize the database
        insertedStatusHistory = statusHistoryRepository.saveAndFlush(statusHistory);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the statusHistory using partial update
        StatusHistory partialUpdatedStatusHistory = new StatusHistory();
        partialUpdatedStatusHistory.setId(statusHistory.getId());

        partialUpdatedStatusHistory
            .previousStatus(UPDATED_PREVIOUS_STATUS)
            .newStatus(UPDATED_NEW_STATUS)
            .changedAt(UPDATED_CHANGED_AT)
            .transitionNote(UPDATED_TRANSITION_NOTE);

        restStatusHistoryMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedStatusHistory.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedStatusHistory))
            )
            .andExpect(status().isOk());

        // Validate the StatusHistory in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertStatusHistoryUpdatableFieldsEquals(partialUpdatedStatusHistory, getPersistedStatusHistory(partialUpdatedStatusHistory));
    }

    @Test
    @Transactional
    void patchNonExistingStatusHistory() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        statusHistory.setId(longCount.incrementAndGet());

        // Create the StatusHistory
        StatusHistoryDTO statusHistoryDTO = statusHistoryMapper.toDto(statusHistory);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restStatusHistoryMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, statusHistoryDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(statusHistoryDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the StatusHistory in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchStatusHistory() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        statusHistory.setId(longCount.incrementAndGet());

        // Create the StatusHistory
        StatusHistoryDTO statusHistoryDTO = statusHistoryMapper.toDto(statusHistory);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restStatusHistoryMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(statusHistoryDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the StatusHistory in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamStatusHistory() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        statusHistory.setId(longCount.incrementAndGet());

        // Create the StatusHistory
        StatusHistoryDTO statusHistoryDTO = statusHistoryMapper.toDto(statusHistory);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restStatusHistoryMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(statusHistoryDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the StatusHistory in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteStatusHistory() throws Exception {
        // Initialize the database
        insertedStatusHistory = statusHistoryRepository.saveAndFlush(statusHistory);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the statusHistory
        restStatusHistoryMockMvc
            .perform(delete(ENTITY_API_URL_ID, statusHistory.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return statusHistoryRepository.count();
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

    protected StatusHistory getPersistedStatusHistory(StatusHistory statusHistory) {
        return statusHistoryRepository.findById(statusHistory.getId()).orElseThrow();
    }

    protected void assertPersistedStatusHistoryToMatchAllProperties(StatusHistory expectedStatusHistory) {
        assertStatusHistoryAllPropertiesEquals(expectedStatusHistory, getPersistedStatusHistory(expectedStatusHistory));
    }

    protected void assertPersistedStatusHistoryToMatchUpdatableProperties(StatusHistory expectedStatusHistory) {
        assertStatusHistoryAllUpdatablePropertiesEquals(expectedStatusHistory, getPersistedStatusHistory(expectedStatusHistory));
    }
}
