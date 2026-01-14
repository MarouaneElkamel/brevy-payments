package com.brevy.payments.web.rest;

import static com.brevy.payments.domain.InstallmentPlanAsserts.*;
import static com.brevy.payments.web.rest.TestUtil.createUpdateProxyForBean;
import static com.brevy.payments.web.rest.TestUtil.sameNumber;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.brevy.payments.IntegrationTest;
import com.brevy.payments.domain.InstallmentPlan;
import com.brevy.payments.repository.InstallmentPlanRepository;
import com.brevy.payments.service.dto.InstallmentPlanDTO;
import com.brevy.payments.service.mapper.InstallmentPlanMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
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
 * Integration tests for the {@link InstallmentPlanResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class InstallmentPlanResourceIT {

    private static final Integer DEFAULT_TOTAL_INSTALLMENTS = 1;
    private static final Integer UPDATED_TOTAL_INSTALLMENTS = 2;

    private static final BigDecimal DEFAULT_AMOUNT_PER_INSTALLMENT = new BigDecimal(1);
    private static final BigDecimal UPDATED_AMOUNT_PER_INSTALLMENT = new BigDecimal(2);

    private static final Integer DEFAULT_INSTALLMENTS_PAID = 1;
    private static final Integer UPDATED_INSTALLMENTS_PAID = 2;

    private static final LocalDate DEFAULT_NEXT_DUE_DATE = LocalDate.ofEpochDay(0L);
    private static final LocalDate UPDATED_NEXT_DUE_DATE = LocalDate.now(ZoneId.systemDefault());

    private static final String ENTITY_API_URL = "/api/installment-plans";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static Random random = new Random();
    private static AtomicLong longCount = new AtomicLong(random.nextInt() + (2L * Integer.MAX_VALUE));

    @Autowired
    private ObjectMapper om;

    @Autowired
    private InstallmentPlanRepository installmentPlanRepository;

    @Autowired
    private InstallmentPlanMapper installmentPlanMapper;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restInstallmentPlanMockMvc;

    private InstallmentPlan installmentPlan;

    private InstallmentPlan insertedInstallmentPlan;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static InstallmentPlan createEntity() {
        return new InstallmentPlan()
            .totalInstallments(DEFAULT_TOTAL_INSTALLMENTS)
            .amountPerInstallment(DEFAULT_AMOUNT_PER_INSTALLMENT)
            .installmentsPaid(DEFAULT_INSTALLMENTS_PAID)
            .nextDueDate(DEFAULT_NEXT_DUE_DATE);
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static InstallmentPlan createUpdatedEntity() {
        return new InstallmentPlan()
            .totalInstallments(UPDATED_TOTAL_INSTALLMENTS)
            .amountPerInstallment(UPDATED_AMOUNT_PER_INSTALLMENT)
            .installmentsPaid(UPDATED_INSTALLMENTS_PAID)
            .nextDueDate(UPDATED_NEXT_DUE_DATE);
    }

    @BeforeEach
    void initTest() {
        installmentPlan = createEntity();
    }

    @AfterEach
    void cleanup() {
        if (insertedInstallmentPlan != null) {
            installmentPlanRepository.delete(insertedInstallmentPlan);
            insertedInstallmentPlan = null;
        }
    }

    @Test
    @Transactional
    void createInstallmentPlan() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the InstallmentPlan
        InstallmentPlanDTO installmentPlanDTO = installmentPlanMapper.toDto(installmentPlan);
        var returnedInstallmentPlanDTO = om.readValue(
            restInstallmentPlanMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(installmentPlanDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            InstallmentPlanDTO.class
        );

        // Validate the InstallmentPlan in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedInstallmentPlan = installmentPlanMapper.toEntity(returnedInstallmentPlanDTO);
        assertInstallmentPlanUpdatableFieldsEquals(returnedInstallmentPlan, getPersistedInstallmentPlan(returnedInstallmentPlan));

        insertedInstallmentPlan = returnedInstallmentPlan;
    }

    @Test
    @Transactional
    void createInstallmentPlanWithExistingId() throws Exception {
        // Create the InstallmentPlan with an existing ID
        installmentPlan.setId(1L);
        InstallmentPlanDTO installmentPlanDTO = installmentPlanMapper.toDto(installmentPlan);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restInstallmentPlanMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(installmentPlanDTO)))
            .andExpect(status().isBadRequest());

        // Validate the InstallmentPlan in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void getAllInstallmentPlans() throws Exception {
        // Initialize the database
        insertedInstallmentPlan = installmentPlanRepository.saveAndFlush(installmentPlan);

        // Get all the installmentPlanList
        restInstallmentPlanMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(installmentPlan.getId().intValue())))
            .andExpect(jsonPath("$.[*].totalInstallments").value(hasItem(DEFAULT_TOTAL_INSTALLMENTS)))
            .andExpect(jsonPath("$.[*].amountPerInstallment").value(hasItem(sameNumber(DEFAULT_AMOUNT_PER_INSTALLMENT))))
            .andExpect(jsonPath("$.[*].installmentsPaid").value(hasItem(DEFAULT_INSTALLMENTS_PAID)))
            .andExpect(jsonPath("$.[*].nextDueDate").value(hasItem(DEFAULT_NEXT_DUE_DATE.toString())));
    }

    @Test
    @Transactional
    void getInstallmentPlan() throws Exception {
        // Initialize the database
        insertedInstallmentPlan = installmentPlanRepository.saveAndFlush(installmentPlan);

        // Get the installmentPlan
        restInstallmentPlanMockMvc
            .perform(get(ENTITY_API_URL_ID, installmentPlan.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(installmentPlan.getId().intValue()))
            .andExpect(jsonPath("$.totalInstallments").value(DEFAULT_TOTAL_INSTALLMENTS))
            .andExpect(jsonPath("$.amountPerInstallment").value(sameNumber(DEFAULT_AMOUNT_PER_INSTALLMENT)))
            .andExpect(jsonPath("$.installmentsPaid").value(DEFAULT_INSTALLMENTS_PAID))
            .andExpect(jsonPath("$.nextDueDate").value(DEFAULT_NEXT_DUE_DATE.toString()));
    }

    @Test
    @Transactional
    void getNonExistingInstallmentPlan() throws Exception {
        // Get the installmentPlan
        restInstallmentPlanMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingInstallmentPlan() throws Exception {
        // Initialize the database
        insertedInstallmentPlan = installmentPlanRepository.saveAndFlush(installmentPlan);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the installmentPlan
        InstallmentPlan updatedInstallmentPlan = installmentPlanRepository.findById(installmentPlan.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedInstallmentPlan are not directly saved in db
        em.detach(updatedInstallmentPlan);
        updatedInstallmentPlan
            .totalInstallments(UPDATED_TOTAL_INSTALLMENTS)
            .amountPerInstallment(UPDATED_AMOUNT_PER_INSTALLMENT)
            .installmentsPaid(UPDATED_INSTALLMENTS_PAID)
            .nextDueDate(UPDATED_NEXT_DUE_DATE);
        InstallmentPlanDTO installmentPlanDTO = installmentPlanMapper.toDto(updatedInstallmentPlan);

        restInstallmentPlanMockMvc
            .perform(
                put(ENTITY_API_URL_ID, installmentPlanDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(installmentPlanDTO))
            )
            .andExpect(status().isOk());

        // Validate the InstallmentPlan in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedInstallmentPlanToMatchAllProperties(updatedInstallmentPlan);
    }

    @Test
    @Transactional
    void putNonExistingInstallmentPlan() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        installmentPlan.setId(longCount.incrementAndGet());

        // Create the InstallmentPlan
        InstallmentPlanDTO installmentPlanDTO = installmentPlanMapper.toDto(installmentPlan);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restInstallmentPlanMockMvc
            .perform(
                put(ENTITY_API_URL_ID, installmentPlanDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(installmentPlanDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the InstallmentPlan in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchInstallmentPlan() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        installmentPlan.setId(longCount.incrementAndGet());

        // Create the InstallmentPlan
        InstallmentPlanDTO installmentPlanDTO = installmentPlanMapper.toDto(installmentPlan);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restInstallmentPlanMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(installmentPlanDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the InstallmentPlan in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamInstallmentPlan() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        installmentPlan.setId(longCount.incrementAndGet());

        // Create the InstallmentPlan
        InstallmentPlanDTO installmentPlanDTO = installmentPlanMapper.toDto(installmentPlan);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restInstallmentPlanMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(installmentPlanDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the InstallmentPlan in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateInstallmentPlanWithPatch() throws Exception {
        // Initialize the database
        insertedInstallmentPlan = installmentPlanRepository.saveAndFlush(installmentPlan);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the installmentPlan using partial update
        InstallmentPlan partialUpdatedInstallmentPlan = new InstallmentPlan();
        partialUpdatedInstallmentPlan.setId(installmentPlan.getId());

        partialUpdatedInstallmentPlan.installmentsPaid(UPDATED_INSTALLMENTS_PAID);

        restInstallmentPlanMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedInstallmentPlan.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedInstallmentPlan))
            )
            .andExpect(status().isOk());

        // Validate the InstallmentPlan in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertInstallmentPlanUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedInstallmentPlan, installmentPlan),
            getPersistedInstallmentPlan(installmentPlan)
        );
    }

    @Test
    @Transactional
    void fullUpdateInstallmentPlanWithPatch() throws Exception {
        // Initialize the database
        insertedInstallmentPlan = installmentPlanRepository.saveAndFlush(installmentPlan);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the installmentPlan using partial update
        InstallmentPlan partialUpdatedInstallmentPlan = new InstallmentPlan();
        partialUpdatedInstallmentPlan.setId(installmentPlan.getId());

        partialUpdatedInstallmentPlan
            .totalInstallments(UPDATED_TOTAL_INSTALLMENTS)
            .amountPerInstallment(UPDATED_AMOUNT_PER_INSTALLMENT)
            .installmentsPaid(UPDATED_INSTALLMENTS_PAID)
            .nextDueDate(UPDATED_NEXT_DUE_DATE);

        restInstallmentPlanMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedInstallmentPlan.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedInstallmentPlan))
            )
            .andExpect(status().isOk());

        // Validate the InstallmentPlan in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertInstallmentPlanUpdatableFieldsEquals(
            partialUpdatedInstallmentPlan,
            getPersistedInstallmentPlan(partialUpdatedInstallmentPlan)
        );
    }

    @Test
    @Transactional
    void patchNonExistingInstallmentPlan() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        installmentPlan.setId(longCount.incrementAndGet());

        // Create the InstallmentPlan
        InstallmentPlanDTO installmentPlanDTO = installmentPlanMapper.toDto(installmentPlan);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restInstallmentPlanMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, installmentPlanDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(installmentPlanDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the InstallmentPlan in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchInstallmentPlan() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        installmentPlan.setId(longCount.incrementAndGet());

        // Create the InstallmentPlan
        InstallmentPlanDTO installmentPlanDTO = installmentPlanMapper.toDto(installmentPlan);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restInstallmentPlanMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(installmentPlanDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the InstallmentPlan in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamInstallmentPlan() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        installmentPlan.setId(longCount.incrementAndGet());

        // Create the InstallmentPlan
        InstallmentPlanDTO installmentPlanDTO = installmentPlanMapper.toDto(installmentPlan);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restInstallmentPlanMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(installmentPlanDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the InstallmentPlan in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteInstallmentPlan() throws Exception {
        // Initialize the database
        insertedInstallmentPlan = installmentPlanRepository.saveAndFlush(installmentPlan);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the installmentPlan
        restInstallmentPlanMockMvc
            .perform(delete(ENTITY_API_URL_ID, installmentPlan.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return installmentPlanRepository.count();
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

    protected InstallmentPlan getPersistedInstallmentPlan(InstallmentPlan installmentPlan) {
        return installmentPlanRepository.findById(installmentPlan.getId()).orElseThrow();
    }

    protected void assertPersistedInstallmentPlanToMatchAllProperties(InstallmentPlan expectedInstallmentPlan) {
        assertInstallmentPlanAllPropertiesEquals(expectedInstallmentPlan, getPersistedInstallmentPlan(expectedInstallmentPlan));
    }

    protected void assertPersistedInstallmentPlanToMatchUpdatableProperties(InstallmentPlan expectedInstallmentPlan) {
        assertInstallmentPlanAllUpdatablePropertiesEquals(expectedInstallmentPlan, getPersistedInstallmentPlan(expectedInstallmentPlan));
    }
}
