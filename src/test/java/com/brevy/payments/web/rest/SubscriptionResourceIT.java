package com.brevy.payments.web.rest;

import static com.brevy.payments.domain.SubscriptionAsserts.*;
import static com.brevy.payments.web.rest.TestUtil.createUpdateProxyForBean;
import static com.brevy.payments.web.rest.TestUtil.sameNumber;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.brevy.payments.IntegrationTest;
import com.brevy.payments.domain.Subscription;
import com.brevy.payments.repository.SubscriptionRepository;
import com.brevy.payments.service.dto.SubscriptionDTO;
import com.brevy.payments.service.mapper.SubscriptionMapper;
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
 * Integration tests for the {@link SubscriptionResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class SubscriptionResourceIT {

    private static final String DEFAULT_EXTERNAL_ID = "AAAAAAAAAA";
    private static final String UPDATED_EXTERNAL_ID = "BBBBBBBBBB";

    private static final Integer DEFAULT_MONTHS_ACTIVE = 1;
    private static final Integer UPDATED_MONTHS_ACTIVE = 2;
    private static final Integer SMALLER_MONTHS_ACTIVE = 1 - 1;

    private static final BigDecimal DEFAULT_MONTHLY_AMOUNT = new BigDecimal(1);
    private static final BigDecimal UPDATED_MONTHLY_AMOUNT = new BigDecimal(2);
    private static final BigDecimal SMALLER_MONTHLY_AMOUNT = new BigDecimal(1 - 1);

    private static final LocalDate DEFAULT_NEXT_BOX_SHIPS_DATE = LocalDate.ofEpochDay(0L);
    private static final LocalDate UPDATED_NEXT_BOX_SHIPS_DATE = LocalDate.now(ZoneId.systemDefault());
    private static final LocalDate SMALLER_NEXT_BOX_SHIPS_DATE = LocalDate.ofEpochDay(-1L);

    private static final String DEFAULT_STATUS = "AAAAAAAAAA";
    private static final String UPDATED_STATUS = "BBBBBBBBBB";

    private static final String ENTITY_API_URL = "/api/subscriptions";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static Random random = new Random();
    private static AtomicLong longCount = new AtomicLong(random.nextInt() + (2L * Integer.MAX_VALUE));

    @Autowired
    private ObjectMapper om;

    @Autowired
    private SubscriptionRepository subscriptionRepository;

    @Autowired
    private SubscriptionMapper subscriptionMapper;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restSubscriptionMockMvc;

    private Subscription subscription;

    private Subscription insertedSubscription;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Subscription createEntity() {
        return new Subscription()
            .externalId(DEFAULT_EXTERNAL_ID)
            .monthsActive(DEFAULT_MONTHS_ACTIVE)
            .monthlyAmount(DEFAULT_MONTHLY_AMOUNT)
            .nextBoxShipsDate(DEFAULT_NEXT_BOX_SHIPS_DATE)
            .status(DEFAULT_STATUS);
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Subscription createUpdatedEntity() {
        return new Subscription()
            .externalId(UPDATED_EXTERNAL_ID)
            .monthsActive(UPDATED_MONTHS_ACTIVE)
            .monthlyAmount(UPDATED_MONTHLY_AMOUNT)
            .nextBoxShipsDate(UPDATED_NEXT_BOX_SHIPS_DATE)
            .status(UPDATED_STATUS);
    }

    @BeforeEach
    void initTest() {
        subscription = createEntity();
    }

    @AfterEach
    void cleanup() {
        if (insertedSubscription != null) {
            subscriptionRepository.delete(insertedSubscription);
            insertedSubscription = null;
        }
    }

    @Test
    @Transactional
    void createSubscription() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the Subscription
        SubscriptionDTO subscriptionDTO = subscriptionMapper.toDto(subscription);
        var returnedSubscriptionDTO = om.readValue(
            restSubscriptionMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(subscriptionDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            SubscriptionDTO.class
        );

        // Validate the Subscription in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedSubscription = subscriptionMapper.toEntity(returnedSubscriptionDTO);
        assertSubscriptionUpdatableFieldsEquals(returnedSubscription, getPersistedSubscription(returnedSubscription));

        insertedSubscription = returnedSubscription;
    }

    @Test
    @Transactional
    void createSubscriptionWithExistingId() throws Exception {
        // Create the Subscription with an existing ID
        subscription.setId(1L);
        SubscriptionDTO subscriptionDTO = subscriptionMapper.toDto(subscription);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restSubscriptionMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(subscriptionDTO)))
            .andExpect(status().isBadRequest());

        // Validate the Subscription in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void getAllSubscriptions() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList
        restSubscriptionMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(subscription.getId().intValue())))
            .andExpect(jsonPath("$.[*].externalId").value(hasItem(DEFAULT_EXTERNAL_ID)))
            .andExpect(jsonPath("$.[*].monthsActive").value(hasItem(DEFAULT_MONTHS_ACTIVE)))
            .andExpect(jsonPath("$.[*].monthlyAmount").value(hasItem(sameNumber(DEFAULT_MONTHLY_AMOUNT))))
            .andExpect(jsonPath("$.[*].nextBoxShipsDate").value(hasItem(DEFAULT_NEXT_BOX_SHIPS_DATE.toString())))
            .andExpect(jsonPath("$.[*].status").value(hasItem(DEFAULT_STATUS)));
    }

    @Test
    @Transactional
    void getSubscription() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get the subscription
        restSubscriptionMockMvc
            .perform(get(ENTITY_API_URL_ID, subscription.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(subscription.getId().intValue()))
            .andExpect(jsonPath("$.externalId").value(DEFAULT_EXTERNAL_ID))
            .andExpect(jsonPath("$.monthsActive").value(DEFAULT_MONTHS_ACTIVE))
            .andExpect(jsonPath("$.monthlyAmount").value(sameNumber(DEFAULT_MONTHLY_AMOUNT)))
            .andExpect(jsonPath("$.nextBoxShipsDate").value(DEFAULT_NEXT_BOX_SHIPS_DATE.toString()))
            .andExpect(jsonPath("$.status").value(DEFAULT_STATUS));
    }

    @Test
    @Transactional
    void getSubscriptionsByIdFiltering() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        Long id = subscription.getId();

        defaultSubscriptionFiltering("id.equals=" + id, "id.notEquals=" + id);

        defaultSubscriptionFiltering("id.greaterThanOrEqual=" + id, "id.greaterThan=" + id);

        defaultSubscriptionFiltering("id.lessThanOrEqual=" + id, "id.lessThan=" + id);
    }

    @Test
    @Transactional
    void getAllSubscriptionsByExternalIdIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where externalId equals to
        defaultSubscriptionFiltering("externalId.equals=" + DEFAULT_EXTERNAL_ID, "externalId.equals=" + UPDATED_EXTERNAL_ID);
    }

    @Test
    @Transactional
    void getAllSubscriptionsByExternalIdIsInShouldWork() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where externalId in
        defaultSubscriptionFiltering(
            "externalId.in=" + DEFAULT_EXTERNAL_ID + "," + UPDATED_EXTERNAL_ID,
            "externalId.in=" + UPDATED_EXTERNAL_ID
        );
    }

    @Test
    @Transactional
    void getAllSubscriptionsByExternalIdIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where externalId is not null
        defaultSubscriptionFiltering("externalId.specified=true", "externalId.specified=false");
    }

    @Test
    @Transactional
    void getAllSubscriptionsByExternalIdContainsSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where externalId contains
        defaultSubscriptionFiltering("externalId.contains=" + DEFAULT_EXTERNAL_ID, "externalId.contains=" + UPDATED_EXTERNAL_ID);
    }

    @Test
    @Transactional
    void getAllSubscriptionsByExternalIdNotContainsSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where externalId does not contain
        defaultSubscriptionFiltering(
            "externalId.doesNotContain=" + UPDATED_EXTERNAL_ID,
            "externalId.doesNotContain=" + DEFAULT_EXTERNAL_ID
        );
    }

    @Test
    @Transactional
    void getAllSubscriptionsByMonthsActiveIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where monthsActive equals to
        defaultSubscriptionFiltering("monthsActive.equals=" + DEFAULT_MONTHS_ACTIVE, "monthsActive.equals=" + UPDATED_MONTHS_ACTIVE);
    }

    @Test
    @Transactional
    void getAllSubscriptionsByMonthsActiveIsInShouldWork() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where monthsActive in
        defaultSubscriptionFiltering(
            "monthsActive.in=" + DEFAULT_MONTHS_ACTIVE + "," + UPDATED_MONTHS_ACTIVE,
            "monthsActive.in=" + UPDATED_MONTHS_ACTIVE
        );
    }

    @Test
    @Transactional
    void getAllSubscriptionsByMonthsActiveIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where monthsActive is not null
        defaultSubscriptionFiltering("monthsActive.specified=true", "monthsActive.specified=false");
    }

    @Test
    @Transactional
    void getAllSubscriptionsByMonthsActiveIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where monthsActive is greater than or equal to
        defaultSubscriptionFiltering(
            "monthsActive.greaterThanOrEqual=" + DEFAULT_MONTHS_ACTIVE,
            "monthsActive.greaterThanOrEqual=" + UPDATED_MONTHS_ACTIVE
        );
    }

    @Test
    @Transactional
    void getAllSubscriptionsByMonthsActiveIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where monthsActive is less than or equal to
        defaultSubscriptionFiltering(
            "monthsActive.lessThanOrEqual=" + DEFAULT_MONTHS_ACTIVE,
            "monthsActive.lessThanOrEqual=" + SMALLER_MONTHS_ACTIVE
        );
    }

    @Test
    @Transactional
    void getAllSubscriptionsByMonthsActiveIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where monthsActive is less than
        defaultSubscriptionFiltering("monthsActive.lessThan=" + UPDATED_MONTHS_ACTIVE, "monthsActive.lessThan=" + DEFAULT_MONTHS_ACTIVE);
    }

    @Test
    @Transactional
    void getAllSubscriptionsByMonthsActiveIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where monthsActive is greater than
        defaultSubscriptionFiltering(
            "monthsActive.greaterThan=" + SMALLER_MONTHS_ACTIVE,
            "monthsActive.greaterThan=" + DEFAULT_MONTHS_ACTIVE
        );
    }

    @Test
    @Transactional
    void getAllSubscriptionsByMonthlyAmountIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where monthlyAmount equals to
        defaultSubscriptionFiltering("monthlyAmount.equals=" + DEFAULT_MONTHLY_AMOUNT, "monthlyAmount.equals=" + UPDATED_MONTHLY_AMOUNT);
    }

    @Test
    @Transactional
    void getAllSubscriptionsByMonthlyAmountIsInShouldWork() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where monthlyAmount in
        defaultSubscriptionFiltering(
            "monthlyAmount.in=" + DEFAULT_MONTHLY_AMOUNT + "," + UPDATED_MONTHLY_AMOUNT,
            "monthlyAmount.in=" + UPDATED_MONTHLY_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllSubscriptionsByMonthlyAmountIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where monthlyAmount is not null
        defaultSubscriptionFiltering("monthlyAmount.specified=true", "monthlyAmount.specified=false");
    }

    @Test
    @Transactional
    void getAllSubscriptionsByMonthlyAmountIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where monthlyAmount is greater than or equal to
        defaultSubscriptionFiltering(
            "monthlyAmount.greaterThanOrEqual=" + DEFAULT_MONTHLY_AMOUNT,
            "monthlyAmount.greaterThanOrEqual=" + UPDATED_MONTHLY_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllSubscriptionsByMonthlyAmountIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where monthlyAmount is less than or equal to
        defaultSubscriptionFiltering(
            "monthlyAmount.lessThanOrEqual=" + DEFAULT_MONTHLY_AMOUNT,
            "monthlyAmount.lessThanOrEqual=" + SMALLER_MONTHLY_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllSubscriptionsByMonthlyAmountIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where monthlyAmount is less than
        defaultSubscriptionFiltering(
            "monthlyAmount.lessThan=" + UPDATED_MONTHLY_AMOUNT,
            "monthlyAmount.lessThan=" + DEFAULT_MONTHLY_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllSubscriptionsByMonthlyAmountIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where monthlyAmount is greater than
        defaultSubscriptionFiltering(
            "monthlyAmount.greaterThan=" + SMALLER_MONTHLY_AMOUNT,
            "monthlyAmount.greaterThan=" + DEFAULT_MONTHLY_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllSubscriptionsByNextBoxShipsDateIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where nextBoxShipsDate equals to
        defaultSubscriptionFiltering(
            "nextBoxShipsDate.equals=" + DEFAULT_NEXT_BOX_SHIPS_DATE,
            "nextBoxShipsDate.equals=" + UPDATED_NEXT_BOX_SHIPS_DATE
        );
    }

    @Test
    @Transactional
    void getAllSubscriptionsByNextBoxShipsDateIsInShouldWork() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where nextBoxShipsDate in
        defaultSubscriptionFiltering(
            "nextBoxShipsDate.in=" + DEFAULT_NEXT_BOX_SHIPS_DATE + "," + UPDATED_NEXT_BOX_SHIPS_DATE,
            "nextBoxShipsDate.in=" + UPDATED_NEXT_BOX_SHIPS_DATE
        );
    }

    @Test
    @Transactional
    void getAllSubscriptionsByNextBoxShipsDateIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where nextBoxShipsDate is not null
        defaultSubscriptionFiltering("nextBoxShipsDate.specified=true", "nextBoxShipsDate.specified=false");
    }

    @Test
    @Transactional
    void getAllSubscriptionsByNextBoxShipsDateIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where nextBoxShipsDate is greater than or equal to
        defaultSubscriptionFiltering(
            "nextBoxShipsDate.greaterThanOrEqual=" + DEFAULT_NEXT_BOX_SHIPS_DATE,
            "nextBoxShipsDate.greaterThanOrEqual=" + UPDATED_NEXT_BOX_SHIPS_DATE
        );
    }

    @Test
    @Transactional
    void getAllSubscriptionsByNextBoxShipsDateIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where nextBoxShipsDate is less than or equal to
        defaultSubscriptionFiltering(
            "nextBoxShipsDate.lessThanOrEqual=" + DEFAULT_NEXT_BOX_SHIPS_DATE,
            "nextBoxShipsDate.lessThanOrEqual=" + SMALLER_NEXT_BOX_SHIPS_DATE
        );
    }

    @Test
    @Transactional
    void getAllSubscriptionsByNextBoxShipsDateIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where nextBoxShipsDate is less than
        defaultSubscriptionFiltering(
            "nextBoxShipsDate.lessThan=" + UPDATED_NEXT_BOX_SHIPS_DATE,
            "nextBoxShipsDate.lessThan=" + DEFAULT_NEXT_BOX_SHIPS_DATE
        );
    }

    @Test
    @Transactional
    void getAllSubscriptionsByNextBoxShipsDateIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where nextBoxShipsDate is greater than
        defaultSubscriptionFiltering(
            "nextBoxShipsDate.greaterThan=" + SMALLER_NEXT_BOX_SHIPS_DATE,
            "nextBoxShipsDate.greaterThan=" + DEFAULT_NEXT_BOX_SHIPS_DATE
        );
    }

    @Test
    @Transactional
    void getAllSubscriptionsByStatusIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where status equals to
        defaultSubscriptionFiltering("status.equals=" + DEFAULT_STATUS, "status.equals=" + UPDATED_STATUS);
    }

    @Test
    @Transactional
    void getAllSubscriptionsByStatusIsInShouldWork() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where status in
        defaultSubscriptionFiltering("status.in=" + DEFAULT_STATUS + "," + UPDATED_STATUS, "status.in=" + UPDATED_STATUS);
    }

    @Test
    @Transactional
    void getAllSubscriptionsByStatusIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where status is not null
        defaultSubscriptionFiltering("status.specified=true", "status.specified=false");
    }

    @Test
    @Transactional
    void getAllSubscriptionsByStatusContainsSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where status contains
        defaultSubscriptionFiltering("status.contains=" + DEFAULT_STATUS, "status.contains=" + UPDATED_STATUS);
    }

    @Test
    @Transactional
    void getAllSubscriptionsByStatusNotContainsSomething() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        // Get all the subscriptionList where status does not contain
        defaultSubscriptionFiltering("status.doesNotContain=" + UPDATED_STATUS, "status.doesNotContain=" + DEFAULT_STATUS);
    }

    private void defaultSubscriptionFiltering(String shouldBeFound, String shouldNotBeFound) throws Exception {
        defaultSubscriptionShouldBeFound(shouldBeFound);
        defaultSubscriptionShouldNotBeFound(shouldNotBeFound);
    }

    /**
     * Executes the search, and checks that the default entity is returned.
     */
    private void defaultSubscriptionShouldBeFound(String filter) throws Exception {
        restSubscriptionMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(subscription.getId().intValue())))
            .andExpect(jsonPath("$.[*].externalId").value(hasItem(DEFAULT_EXTERNAL_ID)))
            .andExpect(jsonPath("$.[*].monthsActive").value(hasItem(DEFAULT_MONTHS_ACTIVE)))
            .andExpect(jsonPath("$.[*].monthlyAmount").value(hasItem(sameNumber(DEFAULT_MONTHLY_AMOUNT))))
            .andExpect(jsonPath("$.[*].nextBoxShipsDate").value(hasItem(DEFAULT_NEXT_BOX_SHIPS_DATE.toString())))
            .andExpect(jsonPath("$.[*].status").value(hasItem(DEFAULT_STATUS)));

        // Check, that the count call also returns 1
        restSubscriptionMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("1"));
    }

    /**
     * Executes the search, and checks that the default entity is not returned.
     */
    private void defaultSubscriptionShouldNotBeFound(String filter) throws Exception {
        restSubscriptionMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());

        // Check, that the count call also returns 0
        restSubscriptionMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("0"));
    }

    @Test
    @Transactional
    void getNonExistingSubscription() throws Exception {
        // Get the subscription
        restSubscriptionMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingSubscription() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the subscription
        Subscription updatedSubscription = subscriptionRepository.findById(subscription.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedSubscription are not directly saved in db
        em.detach(updatedSubscription);
        updatedSubscription
            .externalId(UPDATED_EXTERNAL_ID)
            .monthsActive(UPDATED_MONTHS_ACTIVE)
            .monthlyAmount(UPDATED_MONTHLY_AMOUNT)
            .nextBoxShipsDate(UPDATED_NEXT_BOX_SHIPS_DATE)
            .status(UPDATED_STATUS);
        SubscriptionDTO subscriptionDTO = subscriptionMapper.toDto(updatedSubscription);

        restSubscriptionMockMvc
            .perform(
                put(ENTITY_API_URL_ID, subscriptionDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(subscriptionDTO))
            )
            .andExpect(status().isOk());

        // Validate the Subscription in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedSubscriptionToMatchAllProperties(updatedSubscription);
    }

    @Test
    @Transactional
    void putNonExistingSubscription() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        subscription.setId(longCount.incrementAndGet());

        // Create the Subscription
        SubscriptionDTO subscriptionDTO = subscriptionMapper.toDto(subscription);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restSubscriptionMockMvc
            .perform(
                put(ENTITY_API_URL_ID, subscriptionDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(subscriptionDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Subscription in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchSubscription() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        subscription.setId(longCount.incrementAndGet());

        // Create the Subscription
        SubscriptionDTO subscriptionDTO = subscriptionMapper.toDto(subscription);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restSubscriptionMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(subscriptionDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Subscription in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamSubscription() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        subscription.setId(longCount.incrementAndGet());

        // Create the Subscription
        SubscriptionDTO subscriptionDTO = subscriptionMapper.toDto(subscription);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restSubscriptionMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(subscriptionDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Subscription in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateSubscriptionWithPatch() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the subscription using partial update
        Subscription partialUpdatedSubscription = new Subscription();
        partialUpdatedSubscription.setId(subscription.getId());

        partialUpdatedSubscription.monthsActive(UPDATED_MONTHS_ACTIVE).status(UPDATED_STATUS);

        restSubscriptionMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedSubscription.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedSubscription))
            )
            .andExpect(status().isOk());

        // Validate the Subscription in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertSubscriptionUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedSubscription, subscription),
            getPersistedSubscription(subscription)
        );
    }

    @Test
    @Transactional
    void fullUpdateSubscriptionWithPatch() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the subscription using partial update
        Subscription partialUpdatedSubscription = new Subscription();
        partialUpdatedSubscription.setId(subscription.getId());

        partialUpdatedSubscription
            .externalId(UPDATED_EXTERNAL_ID)
            .monthsActive(UPDATED_MONTHS_ACTIVE)
            .monthlyAmount(UPDATED_MONTHLY_AMOUNT)
            .nextBoxShipsDate(UPDATED_NEXT_BOX_SHIPS_DATE)
            .status(UPDATED_STATUS);

        restSubscriptionMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedSubscription.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedSubscription))
            )
            .andExpect(status().isOk());

        // Validate the Subscription in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertSubscriptionUpdatableFieldsEquals(partialUpdatedSubscription, getPersistedSubscription(partialUpdatedSubscription));
    }

    @Test
    @Transactional
    void patchNonExistingSubscription() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        subscription.setId(longCount.incrementAndGet());

        // Create the Subscription
        SubscriptionDTO subscriptionDTO = subscriptionMapper.toDto(subscription);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restSubscriptionMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, subscriptionDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(subscriptionDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Subscription in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchSubscription() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        subscription.setId(longCount.incrementAndGet());

        // Create the Subscription
        SubscriptionDTO subscriptionDTO = subscriptionMapper.toDto(subscription);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restSubscriptionMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(subscriptionDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Subscription in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamSubscription() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        subscription.setId(longCount.incrementAndGet());

        // Create the Subscription
        SubscriptionDTO subscriptionDTO = subscriptionMapper.toDto(subscription);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restSubscriptionMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(subscriptionDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Subscription in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteSubscription() throws Exception {
        // Initialize the database
        insertedSubscription = subscriptionRepository.saveAndFlush(subscription);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the subscription
        restSubscriptionMockMvc
            .perform(delete(ENTITY_API_URL_ID, subscription.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return subscriptionRepository.count();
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

    protected Subscription getPersistedSubscription(Subscription subscription) {
        return subscriptionRepository.findById(subscription.getId()).orElseThrow();
    }

    protected void assertPersistedSubscriptionToMatchAllProperties(Subscription expectedSubscription) {
        assertSubscriptionAllPropertiesEquals(expectedSubscription, getPersistedSubscription(expectedSubscription));
    }

    protected void assertPersistedSubscriptionToMatchUpdatableProperties(Subscription expectedSubscription) {
        assertSubscriptionAllUpdatablePropertiesEquals(expectedSubscription, getPersistedSubscription(expectedSubscription));
    }
}
