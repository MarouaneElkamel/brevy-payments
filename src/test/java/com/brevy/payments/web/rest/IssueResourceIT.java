package com.brevy.payments.web.rest;

import static com.brevy.payments.domain.IssueAsserts.*;
import static com.brevy.payments.web.rest.TestUtil.createUpdateProxyForBean;
import static com.brevy.payments.web.rest.TestUtil.sameNumber;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.brevy.payments.IntegrationTest;
import com.brevy.payments.domain.Customer;
import com.brevy.payments.domain.Decision;
import com.brevy.payments.domain.Issue;
import com.brevy.payments.domain.Transaction;
import com.brevy.payments.domain.enumeration.IssueStatus;
import com.brevy.payments.domain.enumeration.IssueType;
import com.brevy.payments.domain.enumeration.Priority;
import com.brevy.payments.domain.enumeration.RecommendationAction;
import com.brevy.payments.repository.IssueRepository;
import com.brevy.payments.service.dto.IssueDTO;
import com.brevy.payments.service.mapper.IssueMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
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
 * Integration tests for the {@link IssueResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class IssueResourceIT {

    private static final String DEFAULT_EXTERNAL_ID = "AAAAAAAAAA";
    private static final String UPDATED_EXTERNAL_ID = "BBBBBBBBBB";

    private static final IssueType DEFAULT_TYPE = IssueType.DECLINE;
    private static final IssueType UPDATED_TYPE = IssueType.MISSED_INSTALLMENT;

    private static final IssueStatus DEFAULT_STATUS = IssueStatus.PENDING;
    private static final IssueStatus UPDATED_STATUS = IssueStatus.PROCESSING;

    private static final Priority DEFAULT_PRIORITY = Priority.LOW;
    private static final Priority UPDATED_PRIORITY = Priority.MEDIUM;

    private static final BigDecimal DEFAULT_AMOUNT = new BigDecimal(1);
    private static final BigDecimal UPDATED_AMOUNT = new BigDecimal(2);
    private static final BigDecimal SMALLER_AMOUNT = new BigDecimal(1 - 1);

    private static final String DEFAULT_MERCHANT = "AAAAAAAAAA";
    private static final String UPDATED_MERCHANT = "BBBBBBBBBB";

    private static final String DEFAULT_ERROR_CODE = "AAAAAAAAAA";
    private static final String UPDATED_ERROR_CODE = "BBBBBBBBBB";

    private static final Integer DEFAULT_AUTO_RETRY_COUNT = 1;
    private static final Integer UPDATED_AUTO_RETRY_COUNT = 2;
    private static final Integer SMALLER_AUTO_RETRY_COUNT = 1 - 1;

    private static final Boolean DEFAULT_IS_RECURRING = false;
    private static final Boolean UPDATED_IS_RECURRING = true;

    private static final Integer DEFAULT_INSTALLMENT_NUMBER = 1;
    private static final Integer UPDATED_INSTALLMENT_NUMBER = 2;
    private static final Integer SMALLER_INSTALLMENT_NUMBER = 1 - 1;

    private static final Integer DEFAULT_INSTALLMENTS_TOTAL = 1;
    private static final Integer UPDATED_INSTALLMENTS_TOTAL = 2;
    private static final Integer SMALLER_INSTALLMENTS_TOTAL = 1 - 1;

    private static final BigDecimal DEFAULT_AMOUNT_DUE = new BigDecimal(1);
    private static final BigDecimal UPDATED_AMOUNT_DUE = new BigDecimal(2);
    private static final BigDecimal SMALLER_AMOUNT_DUE = new BigDecimal(1 - 1);

    private static final Integer DEFAULT_DAYS_OVERDUE = 1;
    private static final Integer UPDATED_DAYS_OVERDUE = 2;
    private static final Integer SMALLER_DAYS_OVERDUE = 1 - 1;

    private static final String DEFAULT_REASON = "AAAAAAAAAA";
    private static final String UPDATED_REASON = "BBBBBBBBBB";

    private static final Integer DEFAULT_DAYS_SINCE_PURCHASE = 1;
    private static final Integer UPDATED_DAYS_SINCE_PURCHASE = 2;
    private static final Integer SMALLER_DAYS_SINCE_PURCHASE = 1 - 1;

    private static final Boolean DEFAULT_IS_INSTALLMENT_PLAN = false;
    private static final Boolean UPDATED_IS_INSTALLMENT_PLAN = true;

    private static final Integer DEFAULT_INSTALLMENTS_PAID = 1;
    private static final Integer UPDATED_INSTALLMENTS_PAID = 2;
    private static final Integer SMALLER_INSTALLMENTS_PAID = 1 - 1;

    private static final RecommendationAction DEFAULT_AI_RECOMMENDATION = RecommendationAction.AUTO_RESOLVE;
    private static final RecommendationAction UPDATED_AI_RECOMMENDATION = RecommendationAction.HUMAN_REVIEW;

    private static final Double DEFAULT_AI_CONFIDENCE = 1D;
    private static final Double UPDATED_AI_CONFIDENCE = 2D;
    private static final Double SMALLER_AI_CONFIDENCE = 1D - 1D;

    private static final String DEFAULT_AI_REASONING = "AAAAAAAAAA";
    private static final String UPDATED_AI_REASONING = "BBBBBBBBBB";

    private static final Instant DEFAULT_CREATED_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_CREATED_AT = Instant.now().truncatedTo(ChronoUnit.MILLIS);

    private static final Instant DEFAULT_UPDATED_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_UPDATED_AT = Instant.now().truncatedTo(ChronoUnit.MILLIS);

    private static final String ENTITY_API_URL = "/api/issues";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static Random random = new Random();
    private static AtomicLong longCount = new AtomicLong(random.nextInt() + (2L * Integer.MAX_VALUE));

    @Autowired
    private ObjectMapper om;

    @Autowired
    private IssueRepository issueRepository;

    @Autowired
    private IssueMapper issueMapper;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restIssueMockMvc;

    private Issue issue;

    private Issue insertedIssue;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Issue createEntity() {
        return new Issue()
            .externalId(DEFAULT_EXTERNAL_ID)
            .type(DEFAULT_TYPE)
            .status(DEFAULT_STATUS)
            .priority(DEFAULT_PRIORITY)
            .amount(DEFAULT_AMOUNT)
            .merchant(DEFAULT_MERCHANT)
            .errorCode(DEFAULT_ERROR_CODE)
            .autoRetryCount(DEFAULT_AUTO_RETRY_COUNT)
            .isRecurring(DEFAULT_IS_RECURRING)
            .installmentNumber(DEFAULT_INSTALLMENT_NUMBER)
            .installmentsTotal(DEFAULT_INSTALLMENTS_TOTAL)
            .amountDue(DEFAULT_AMOUNT_DUE)
            .daysOverdue(DEFAULT_DAYS_OVERDUE)
            .reason(DEFAULT_REASON)
            .daysSincePurchase(DEFAULT_DAYS_SINCE_PURCHASE)
            .isInstallmentPlan(DEFAULT_IS_INSTALLMENT_PLAN)
            .installmentsPaid(DEFAULT_INSTALLMENTS_PAID)
            .aiRecommendation(DEFAULT_AI_RECOMMENDATION)
            .aiConfidence(DEFAULT_AI_CONFIDENCE)
            .aiReasoning(DEFAULT_AI_REASONING)
            .createdAt(DEFAULT_CREATED_AT)
            .updatedAt(DEFAULT_UPDATED_AT);
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Issue createUpdatedEntity() {
        return new Issue()
            .externalId(UPDATED_EXTERNAL_ID)
            .type(UPDATED_TYPE)
            .status(UPDATED_STATUS)
            .priority(UPDATED_PRIORITY)
            .amount(UPDATED_AMOUNT)
            .merchant(UPDATED_MERCHANT)
            .errorCode(UPDATED_ERROR_CODE)
            .autoRetryCount(UPDATED_AUTO_RETRY_COUNT)
            .isRecurring(UPDATED_IS_RECURRING)
            .installmentNumber(UPDATED_INSTALLMENT_NUMBER)
            .installmentsTotal(UPDATED_INSTALLMENTS_TOTAL)
            .amountDue(UPDATED_AMOUNT_DUE)
            .daysOverdue(UPDATED_DAYS_OVERDUE)
            .reason(UPDATED_REASON)
            .daysSincePurchase(UPDATED_DAYS_SINCE_PURCHASE)
            .isInstallmentPlan(UPDATED_IS_INSTALLMENT_PLAN)
            .installmentsPaid(UPDATED_INSTALLMENTS_PAID)
            .aiRecommendation(UPDATED_AI_RECOMMENDATION)
            .aiConfidence(UPDATED_AI_CONFIDENCE)
            .aiReasoning(UPDATED_AI_REASONING)
            .createdAt(UPDATED_CREATED_AT)
            .updatedAt(UPDATED_UPDATED_AT);
    }

    @BeforeEach
    void initTest() {
        issue = createEntity();
    }

    @AfterEach
    void cleanup() {
        if (insertedIssue != null) {
            issueRepository.delete(insertedIssue);
            insertedIssue = null;
        }
    }

    @Test
    @Transactional
    void createIssue() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the Issue
        IssueDTO issueDTO = issueMapper.toDto(issue);
        var returnedIssueDTO = om.readValue(
            restIssueMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(issueDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            IssueDTO.class
        );

        // Validate the Issue in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedIssue = issueMapper.toEntity(returnedIssueDTO);
        assertIssueUpdatableFieldsEquals(returnedIssue, getPersistedIssue(returnedIssue));

        insertedIssue = returnedIssue;
    }

    @Test
    @Transactional
    void createIssueWithExistingId() throws Exception {
        // Create the Issue with an existing ID
        issue.setId(1L);
        IssueDTO issueDTO = issueMapper.toDto(issue);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restIssueMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(issueDTO)))
            .andExpect(status().isBadRequest());

        // Validate the Issue in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkExternalIdIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        issue.setExternalId(null);

        // Create the Issue, which fails.
        IssueDTO issueDTO = issueMapper.toDto(issue);

        restIssueMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(issueDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkTypeIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        issue.setType(null);

        // Create the Issue, which fails.
        IssueDTO issueDTO = issueMapper.toDto(issue);

        restIssueMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(issueDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkStatusIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        issue.setStatus(null);

        // Create the Issue, which fails.
        IssueDTO issueDTO = issueMapper.toDto(issue);

        restIssueMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(issueDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkPriorityIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        issue.setPriority(null);

        // Create the Issue, which fails.
        IssueDTO issueDTO = issueMapper.toDto(issue);

        restIssueMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(issueDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkCreatedAtIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        issue.setCreatedAt(null);

        // Create the Issue, which fails.
        IssueDTO issueDTO = issueMapper.toDto(issue);

        restIssueMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(issueDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllIssues() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList
        restIssueMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(issue.getId().intValue())))
            .andExpect(jsonPath("$.[*].externalId").value(hasItem(DEFAULT_EXTERNAL_ID)))
            .andExpect(jsonPath("$.[*].type").value(hasItem(DEFAULT_TYPE.toString())))
            .andExpect(jsonPath("$.[*].status").value(hasItem(DEFAULT_STATUS.toString())))
            .andExpect(jsonPath("$.[*].priority").value(hasItem(DEFAULT_PRIORITY.toString())))
            .andExpect(jsonPath("$.[*].amount").value(hasItem(sameNumber(DEFAULT_AMOUNT))))
            .andExpect(jsonPath("$.[*].merchant").value(hasItem(DEFAULT_MERCHANT)))
            .andExpect(jsonPath("$.[*].errorCode").value(hasItem(DEFAULT_ERROR_CODE)))
            .andExpect(jsonPath("$.[*].autoRetryCount").value(hasItem(DEFAULT_AUTO_RETRY_COUNT)))
            .andExpect(jsonPath("$.[*].isRecurring").value(hasItem(DEFAULT_IS_RECURRING)))
            .andExpect(jsonPath("$.[*].installmentNumber").value(hasItem(DEFAULT_INSTALLMENT_NUMBER)))
            .andExpect(jsonPath("$.[*].installmentsTotal").value(hasItem(DEFAULT_INSTALLMENTS_TOTAL)))
            .andExpect(jsonPath("$.[*].amountDue").value(hasItem(sameNumber(DEFAULT_AMOUNT_DUE))))
            .andExpect(jsonPath("$.[*].daysOverdue").value(hasItem(DEFAULT_DAYS_OVERDUE)))
            .andExpect(jsonPath("$.[*].reason").value(hasItem(DEFAULT_REASON)))
            .andExpect(jsonPath("$.[*].daysSincePurchase").value(hasItem(DEFAULT_DAYS_SINCE_PURCHASE)))
            .andExpect(jsonPath("$.[*].isInstallmentPlan").value(hasItem(DEFAULT_IS_INSTALLMENT_PLAN)))
            .andExpect(jsonPath("$.[*].installmentsPaid").value(hasItem(DEFAULT_INSTALLMENTS_PAID)))
            .andExpect(jsonPath("$.[*].aiRecommendation").value(hasItem(DEFAULT_AI_RECOMMENDATION.toString())))
            .andExpect(jsonPath("$.[*].aiConfidence").value(hasItem(DEFAULT_AI_CONFIDENCE)))
            .andExpect(jsonPath("$.[*].aiReasoning").value(hasItem(DEFAULT_AI_REASONING)))
            .andExpect(jsonPath("$.[*].createdAt").value(hasItem(DEFAULT_CREATED_AT.toString())))
            .andExpect(jsonPath("$.[*].updatedAt").value(hasItem(DEFAULT_UPDATED_AT.toString())));
    }

    @Test
    @Transactional
    void getIssue() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get the issue
        restIssueMockMvc
            .perform(get(ENTITY_API_URL_ID, issue.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(issue.getId().intValue()))
            .andExpect(jsonPath("$.externalId").value(DEFAULT_EXTERNAL_ID))
            .andExpect(jsonPath("$.type").value(DEFAULT_TYPE.toString()))
            .andExpect(jsonPath("$.status").value(DEFAULT_STATUS.toString()))
            .andExpect(jsonPath("$.priority").value(DEFAULT_PRIORITY.toString()))
            .andExpect(jsonPath("$.amount").value(sameNumber(DEFAULT_AMOUNT)))
            .andExpect(jsonPath("$.merchant").value(DEFAULT_MERCHANT))
            .andExpect(jsonPath("$.errorCode").value(DEFAULT_ERROR_CODE))
            .andExpect(jsonPath("$.autoRetryCount").value(DEFAULT_AUTO_RETRY_COUNT))
            .andExpect(jsonPath("$.isRecurring").value(DEFAULT_IS_RECURRING))
            .andExpect(jsonPath("$.installmentNumber").value(DEFAULT_INSTALLMENT_NUMBER))
            .andExpect(jsonPath("$.installmentsTotal").value(DEFAULT_INSTALLMENTS_TOTAL))
            .andExpect(jsonPath("$.amountDue").value(sameNumber(DEFAULT_AMOUNT_DUE)))
            .andExpect(jsonPath("$.daysOverdue").value(DEFAULT_DAYS_OVERDUE))
            .andExpect(jsonPath("$.reason").value(DEFAULT_REASON))
            .andExpect(jsonPath("$.daysSincePurchase").value(DEFAULT_DAYS_SINCE_PURCHASE))
            .andExpect(jsonPath("$.isInstallmentPlan").value(DEFAULT_IS_INSTALLMENT_PLAN))
            .andExpect(jsonPath("$.installmentsPaid").value(DEFAULT_INSTALLMENTS_PAID))
            .andExpect(jsonPath("$.aiRecommendation").value(DEFAULT_AI_RECOMMENDATION.toString()))
            .andExpect(jsonPath("$.aiConfidence").value(DEFAULT_AI_CONFIDENCE))
            .andExpect(jsonPath("$.aiReasoning").value(DEFAULT_AI_REASONING))
            .andExpect(jsonPath("$.createdAt").value(DEFAULT_CREATED_AT.toString()))
            .andExpect(jsonPath("$.updatedAt").value(DEFAULT_UPDATED_AT.toString()));
    }

    @Test
    @Transactional
    void getIssuesByIdFiltering() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        Long id = issue.getId();

        defaultIssueFiltering("id.equals=" + id, "id.notEquals=" + id);

        defaultIssueFiltering("id.greaterThanOrEqual=" + id, "id.greaterThan=" + id);

        defaultIssueFiltering("id.lessThanOrEqual=" + id, "id.lessThan=" + id);
    }

    @Test
    @Transactional
    void getAllIssuesByExternalIdIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where externalId equals to
        defaultIssueFiltering("externalId.equals=" + DEFAULT_EXTERNAL_ID, "externalId.equals=" + UPDATED_EXTERNAL_ID);
    }

    @Test
    @Transactional
    void getAllIssuesByExternalIdIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where externalId in
        defaultIssueFiltering("externalId.in=" + DEFAULT_EXTERNAL_ID + "," + UPDATED_EXTERNAL_ID, "externalId.in=" + UPDATED_EXTERNAL_ID);
    }

    @Test
    @Transactional
    void getAllIssuesByExternalIdIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where externalId is not null
        defaultIssueFiltering("externalId.specified=true", "externalId.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByExternalIdContainsSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where externalId contains
        defaultIssueFiltering("externalId.contains=" + DEFAULT_EXTERNAL_ID, "externalId.contains=" + UPDATED_EXTERNAL_ID);
    }

    @Test
    @Transactional
    void getAllIssuesByExternalIdNotContainsSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where externalId does not contain
        defaultIssueFiltering("externalId.doesNotContain=" + UPDATED_EXTERNAL_ID, "externalId.doesNotContain=" + DEFAULT_EXTERNAL_ID);
    }

    @Test
    @Transactional
    void getAllIssuesByTypeIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where type equals to
        defaultIssueFiltering("type.equals=" + DEFAULT_TYPE, "type.equals=" + UPDATED_TYPE);
    }

    @Test
    @Transactional
    void getAllIssuesByTypeIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where type in
        defaultIssueFiltering("type.in=" + DEFAULT_TYPE + "," + UPDATED_TYPE, "type.in=" + UPDATED_TYPE);
    }

    @Test
    @Transactional
    void getAllIssuesByTypeIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where type is not null
        defaultIssueFiltering("type.specified=true", "type.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByStatusIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where status equals to
        defaultIssueFiltering("status.equals=" + DEFAULT_STATUS, "status.equals=" + UPDATED_STATUS);
    }

    @Test
    @Transactional
    void getAllIssuesByStatusIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where status in
        defaultIssueFiltering("status.in=" + DEFAULT_STATUS + "," + UPDATED_STATUS, "status.in=" + UPDATED_STATUS);
    }

    @Test
    @Transactional
    void getAllIssuesByStatusIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where status is not null
        defaultIssueFiltering("status.specified=true", "status.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByPriorityIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where priority equals to
        defaultIssueFiltering("priority.equals=" + DEFAULT_PRIORITY, "priority.equals=" + UPDATED_PRIORITY);
    }

    @Test
    @Transactional
    void getAllIssuesByPriorityIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where priority in
        defaultIssueFiltering("priority.in=" + DEFAULT_PRIORITY + "," + UPDATED_PRIORITY, "priority.in=" + UPDATED_PRIORITY);
    }

    @Test
    @Transactional
    void getAllIssuesByPriorityIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where priority is not null
        defaultIssueFiltering("priority.specified=true", "priority.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByAmountIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where amount equals to
        defaultIssueFiltering("amount.equals=" + DEFAULT_AMOUNT, "amount.equals=" + UPDATED_AMOUNT);
    }

    @Test
    @Transactional
    void getAllIssuesByAmountIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where amount in
        defaultIssueFiltering("amount.in=" + DEFAULT_AMOUNT + "," + UPDATED_AMOUNT, "amount.in=" + UPDATED_AMOUNT);
    }

    @Test
    @Transactional
    void getAllIssuesByAmountIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where amount is not null
        defaultIssueFiltering("amount.specified=true", "amount.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByAmountIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where amount is greater than or equal to
        defaultIssueFiltering("amount.greaterThanOrEqual=" + DEFAULT_AMOUNT, "amount.greaterThanOrEqual=" + UPDATED_AMOUNT);
    }

    @Test
    @Transactional
    void getAllIssuesByAmountIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where amount is less than or equal to
        defaultIssueFiltering("amount.lessThanOrEqual=" + DEFAULT_AMOUNT, "amount.lessThanOrEqual=" + SMALLER_AMOUNT);
    }

    @Test
    @Transactional
    void getAllIssuesByAmountIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where amount is less than
        defaultIssueFiltering("amount.lessThan=" + UPDATED_AMOUNT, "amount.lessThan=" + DEFAULT_AMOUNT);
    }

    @Test
    @Transactional
    void getAllIssuesByAmountIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where amount is greater than
        defaultIssueFiltering("amount.greaterThan=" + SMALLER_AMOUNT, "amount.greaterThan=" + DEFAULT_AMOUNT);
    }

    @Test
    @Transactional
    void getAllIssuesByMerchantIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where merchant equals to
        defaultIssueFiltering("merchant.equals=" + DEFAULT_MERCHANT, "merchant.equals=" + UPDATED_MERCHANT);
    }

    @Test
    @Transactional
    void getAllIssuesByMerchantIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where merchant in
        defaultIssueFiltering("merchant.in=" + DEFAULT_MERCHANT + "," + UPDATED_MERCHANT, "merchant.in=" + UPDATED_MERCHANT);
    }

    @Test
    @Transactional
    void getAllIssuesByMerchantIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where merchant is not null
        defaultIssueFiltering("merchant.specified=true", "merchant.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByMerchantContainsSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where merchant contains
        defaultIssueFiltering("merchant.contains=" + DEFAULT_MERCHANT, "merchant.contains=" + UPDATED_MERCHANT);
    }

    @Test
    @Transactional
    void getAllIssuesByMerchantNotContainsSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where merchant does not contain
        defaultIssueFiltering("merchant.doesNotContain=" + UPDATED_MERCHANT, "merchant.doesNotContain=" + DEFAULT_MERCHANT);
    }

    @Test
    @Transactional
    void getAllIssuesByErrorCodeIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where errorCode equals to
        defaultIssueFiltering("errorCode.equals=" + DEFAULT_ERROR_CODE, "errorCode.equals=" + UPDATED_ERROR_CODE);
    }

    @Test
    @Transactional
    void getAllIssuesByErrorCodeIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where errorCode in
        defaultIssueFiltering("errorCode.in=" + DEFAULT_ERROR_CODE + "," + UPDATED_ERROR_CODE, "errorCode.in=" + UPDATED_ERROR_CODE);
    }

    @Test
    @Transactional
    void getAllIssuesByErrorCodeIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where errorCode is not null
        defaultIssueFiltering("errorCode.specified=true", "errorCode.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByErrorCodeContainsSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where errorCode contains
        defaultIssueFiltering("errorCode.contains=" + DEFAULT_ERROR_CODE, "errorCode.contains=" + UPDATED_ERROR_CODE);
    }

    @Test
    @Transactional
    void getAllIssuesByErrorCodeNotContainsSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where errorCode does not contain
        defaultIssueFiltering("errorCode.doesNotContain=" + UPDATED_ERROR_CODE, "errorCode.doesNotContain=" + DEFAULT_ERROR_CODE);
    }

    @Test
    @Transactional
    void getAllIssuesByAutoRetryCountIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where autoRetryCount equals to
        defaultIssueFiltering("autoRetryCount.equals=" + DEFAULT_AUTO_RETRY_COUNT, "autoRetryCount.equals=" + UPDATED_AUTO_RETRY_COUNT);
    }

    @Test
    @Transactional
    void getAllIssuesByAutoRetryCountIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where autoRetryCount in
        defaultIssueFiltering(
            "autoRetryCount.in=" + DEFAULT_AUTO_RETRY_COUNT + "," + UPDATED_AUTO_RETRY_COUNT,
            "autoRetryCount.in=" + UPDATED_AUTO_RETRY_COUNT
        );
    }

    @Test
    @Transactional
    void getAllIssuesByAutoRetryCountIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where autoRetryCount is not null
        defaultIssueFiltering("autoRetryCount.specified=true", "autoRetryCount.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByAutoRetryCountIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where autoRetryCount is greater than or equal to
        defaultIssueFiltering(
            "autoRetryCount.greaterThanOrEqual=" + DEFAULT_AUTO_RETRY_COUNT,
            "autoRetryCount.greaterThanOrEqual=" + UPDATED_AUTO_RETRY_COUNT
        );
    }

    @Test
    @Transactional
    void getAllIssuesByAutoRetryCountIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where autoRetryCount is less than or equal to
        defaultIssueFiltering(
            "autoRetryCount.lessThanOrEqual=" + DEFAULT_AUTO_RETRY_COUNT,
            "autoRetryCount.lessThanOrEqual=" + SMALLER_AUTO_RETRY_COUNT
        );
    }

    @Test
    @Transactional
    void getAllIssuesByAutoRetryCountIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where autoRetryCount is less than
        defaultIssueFiltering("autoRetryCount.lessThan=" + UPDATED_AUTO_RETRY_COUNT, "autoRetryCount.lessThan=" + DEFAULT_AUTO_RETRY_COUNT);
    }

    @Test
    @Transactional
    void getAllIssuesByAutoRetryCountIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where autoRetryCount is greater than
        defaultIssueFiltering(
            "autoRetryCount.greaterThan=" + SMALLER_AUTO_RETRY_COUNT,
            "autoRetryCount.greaterThan=" + DEFAULT_AUTO_RETRY_COUNT
        );
    }

    @Test
    @Transactional
    void getAllIssuesByIsRecurringIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where isRecurring equals to
        defaultIssueFiltering("isRecurring.equals=" + DEFAULT_IS_RECURRING, "isRecurring.equals=" + UPDATED_IS_RECURRING);
    }

    @Test
    @Transactional
    void getAllIssuesByIsRecurringIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where isRecurring in
        defaultIssueFiltering(
            "isRecurring.in=" + DEFAULT_IS_RECURRING + "," + UPDATED_IS_RECURRING,
            "isRecurring.in=" + UPDATED_IS_RECURRING
        );
    }

    @Test
    @Transactional
    void getAllIssuesByIsRecurringIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where isRecurring is not null
        defaultIssueFiltering("isRecurring.specified=true", "isRecurring.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentNumberIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentNumber equals to
        defaultIssueFiltering(
            "installmentNumber.equals=" + DEFAULT_INSTALLMENT_NUMBER,
            "installmentNumber.equals=" + UPDATED_INSTALLMENT_NUMBER
        );
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentNumberIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentNumber in
        defaultIssueFiltering(
            "installmentNumber.in=" + DEFAULT_INSTALLMENT_NUMBER + "," + UPDATED_INSTALLMENT_NUMBER,
            "installmentNumber.in=" + UPDATED_INSTALLMENT_NUMBER
        );
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentNumberIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentNumber is not null
        defaultIssueFiltering("installmentNumber.specified=true", "installmentNumber.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentNumberIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentNumber is greater than or equal to
        defaultIssueFiltering(
            "installmentNumber.greaterThanOrEqual=" + DEFAULT_INSTALLMENT_NUMBER,
            "installmentNumber.greaterThanOrEqual=" + UPDATED_INSTALLMENT_NUMBER
        );
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentNumberIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentNumber is less than or equal to
        defaultIssueFiltering(
            "installmentNumber.lessThanOrEqual=" + DEFAULT_INSTALLMENT_NUMBER,
            "installmentNumber.lessThanOrEqual=" + SMALLER_INSTALLMENT_NUMBER
        );
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentNumberIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentNumber is less than
        defaultIssueFiltering(
            "installmentNumber.lessThan=" + UPDATED_INSTALLMENT_NUMBER,
            "installmentNumber.lessThan=" + DEFAULT_INSTALLMENT_NUMBER
        );
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentNumberIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentNumber is greater than
        defaultIssueFiltering(
            "installmentNumber.greaterThan=" + SMALLER_INSTALLMENT_NUMBER,
            "installmentNumber.greaterThan=" + DEFAULT_INSTALLMENT_NUMBER
        );
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentsTotalIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentsTotal equals to
        defaultIssueFiltering(
            "installmentsTotal.equals=" + DEFAULT_INSTALLMENTS_TOTAL,
            "installmentsTotal.equals=" + UPDATED_INSTALLMENTS_TOTAL
        );
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentsTotalIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentsTotal in
        defaultIssueFiltering(
            "installmentsTotal.in=" + DEFAULT_INSTALLMENTS_TOTAL + "," + UPDATED_INSTALLMENTS_TOTAL,
            "installmentsTotal.in=" + UPDATED_INSTALLMENTS_TOTAL
        );
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentsTotalIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentsTotal is not null
        defaultIssueFiltering("installmentsTotal.specified=true", "installmentsTotal.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentsTotalIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentsTotal is greater than or equal to
        defaultIssueFiltering(
            "installmentsTotal.greaterThanOrEqual=" + DEFAULT_INSTALLMENTS_TOTAL,
            "installmentsTotal.greaterThanOrEqual=" + UPDATED_INSTALLMENTS_TOTAL
        );
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentsTotalIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentsTotal is less than or equal to
        defaultIssueFiltering(
            "installmentsTotal.lessThanOrEqual=" + DEFAULT_INSTALLMENTS_TOTAL,
            "installmentsTotal.lessThanOrEqual=" + SMALLER_INSTALLMENTS_TOTAL
        );
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentsTotalIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentsTotal is less than
        defaultIssueFiltering(
            "installmentsTotal.lessThan=" + UPDATED_INSTALLMENTS_TOTAL,
            "installmentsTotal.lessThan=" + DEFAULT_INSTALLMENTS_TOTAL
        );
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentsTotalIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentsTotal is greater than
        defaultIssueFiltering(
            "installmentsTotal.greaterThan=" + SMALLER_INSTALLMENTS_TOTAL,
            "installmentsTotal.greaterThan=" + DEFAULT_INSTALLMENTS_TOTAL
        );
    }

    @Test
    @Transactional
    void getAllIssuesByAmountDueIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where amountDue equals to
        defaultIssueFiltering("amountDue.equals=" + DEFAULT_AMOUNT_DUE, "amountDue.equals=" + UPDATED_AMOUNT_DUE);
    }

    @Test
    @Transactional
    void getAllIssuesByAmountDueIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where amountDue in
        defaultIssueFiltering("amountDue.in=" + DEFAULT_AMOUNT_DUE + "," + UPDATED_AMOUNT_DUE, "amountDue.in=" + UPDATED_AMOUNT_DUE);
    }

    @Test
    @Transactional
    void getAllIssuesByAmountDueIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where amountDue is not null
        defaultIssueFiltering("amountDue.specified=true", "amountDue.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByAmountDueIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where amountDue is greater than or equal to
        defaultIssueFiltering("amountDue.greaterThanOrEqual=" + DEFAULT_AMOUNT_DUE, "amountDue.greaterThanOrEqual=" + UPDATED_AMOUNT_DUE);
    }

    @Test
    @Transactional
    void getAllIssuesByAmountDueIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where amountDue is less than or equal to
        defaultIssueFiltering("amountDue.lessThanOrEqual=" + DEFAULT_AMOUNT_DUE, "amountDue.lessThanOrEqual=" + SMALLER_AMOUNT_DUE);
    }

    @Test
    @Transactional
    void getAllIssuesByAmountDueIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where amountDue is less than
        defaultIssueFiltering("amountDue.lessThan=" + UPDATED_AMOUNT_DUE, "amountDue.lessThan=" + DEFAULT_AMOUNT_DUE);
    }

    @Test
    @Transactional
    void getAllIssuesByAmountDueIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where amountDue is greater than
        defaultIssueFiltering("amountDue.greaterThan=" + SMALLER_AMOUNT_DUE, "amountDue.greaterThan=" + DEFAULT_AMOUNT_DUE);
    }

    @Test
    @Transactional
    void getAllIssuesByDaysOverdueIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where daysOverdue equals to
        defaultIssueFiltering("daysOverdue.equals=" + DEFAULT_DAYS_OVERDUE, "daysOverdue.equals=" + UPDATED_DAYS_OVERDUE);
    }

    @Test
    @Transactional
    void getAllIssuesByDaysOverdueIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where daysOverdue in
        defaultIssueFiltering(
            "daysOverdue.in=" + DEFAULT_DAYS_OVERDUE + "," + UPDATED_DAYS_OVERDUE,
            "daysOverdue.in=" + UPDATED_DAYS_OVERDUE
        );
    }

    @Test
    @Transactional
    void getAllIssuesByDaysOverdueIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where daysOverdue is not null
        defaultIssueFiltering("daysOverdue.specified=true", "daysOverdue.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByDaysOverdueIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where daysOverdue is greater than or equal to
        defaultIssueFiltering(
            "daysOverdue.greaterThanOrEqual=" + DEFAULT_DAYS_OVERDUE,
            "daysOverdue.greaterThanOrEqual=" + UPDATED_DAYS_OVERDUE
        );
    }

    @Test
    @Transactional
    void getAllIssuesByDaysOverdueIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where daysOverdue is less than or equal to
        defaultIssueFiltering("daysOverdue.lessThanOrEqual=" + DEFAULT_DAYS_OVERDUE, "daysOverdue.lessThanOrEqual=" + SMALLER_DAYS_OVERDUE);
    }

    @Test
    @Transactional
    void getAllIssuesByDaysOverdueIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where daysOverdue is less than
        defaultIssueFiltering("daysOverdue.lessThan=" + UPDATED_DAYS_OVERDUE, "daysOverdue.lessThan=" + DEFAULT_DAYS_OVERDUE);
    }

    @Test
    @Transactional
    void getAllIssuesByDaysOverdueIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where daysOverdue is greater than
        defaultIssueFiltering("daysOverdue.greaterThan=" + SMALLER_DAYS_OVERDUE, "daysOverdue.greaterThan=" + DEFAULT_DAYS_OVERDUE);
    }

    @Test
    @Transactional
    void getAllIssuesByReasonIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where reason equals to
        defaultIssueFiltering("reason.equals=" + DEFAULT_REASON, "reason.equals=" + UPDATED_REASON);
    }

    @Test
    @Transactional
    void getAllIssuesByReasonIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where reason in
        defaultIssueFiltering("reason.in=" + DEFAULT_REASON + "," + UPDATED_REASON, "reason.in=" + UPDATED_REASON);
    }

    @Test
    @Transactional
    void getAllIssuesByReasonIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where reason is not null
        defaultIssueFiltering("reason.specified=true", "reason.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByReasonContainsSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where reason contains
        defaultIssueFiltering("reason.contains=" + DEFAULT_REASON, "reason.contains=" + UPDATED_REASON);
    }

    @Test
    @Transactional
    void getAllIssuesByReasonNotContainsSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where reason does not contain
        defaultIssueFiltering("reason.doesNotContain=" + UPDATED_REASON, "reason.doesNotContain=" + DEFAULT_REASON);
    }

    @Test
    @Transactional
    void getAllIssuesByDaysSincePurchaseIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where daysSincePurchase equals to
        defaultIssueFiltering(
            "daysSincePurchase.equals=" + DEFAULT_DAYS_SINCE_PURCHASE,
            "daysSincePurchase.equals=" + UPDATED_DAYS_SINCE_PURCHASE
        );
    }

    @Test
    @Transactional
    void getAllIssuesByDaysSincePurchaseIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where daysSincePurchase in
        defaultIssueFiltering(
            "daysSincePurchase.in=" + DEFAULT_DAYS_SINCE_PURCHASE + "," + UPDATED_DAYS_SINCE_PURCHASE,
            "daysSincePurchase.in=" + UPDATED_DAYS_SINCE_PURCHASE
        );
    }

    @Test
    @Transactional
    void getAllIssuesByDaysSincePurchaseIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where daysSincePurchase is not null
        defaultIssueFiltering("daysSincePurchase.specified=true", "daysSincePurchase.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByDaysSincePurchaseIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where daysSincePurchase is greater than or equal to
        defaultIssueFiltering(
            "daysSincePurchase.greaterThanOrEqual=" + DEFAULT_DAYS_SINCE_PURCHASE,
            "daysSincePurchase.greaterThanOrEqual=" + UPDATED_DAYS_SINCE_PURCHASE
        );
    }

    @Test
    @Transactional
    void getAllIssuesByDaysSincePurchaseIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where daysSincePurchase is less than or equal to
        defaultIssueFiltering(
            "daysSincePurchase.lessThanOrEqual=" + DEFAULT_DAYS_SINCE_PURCHASE,
            "daysSincePurchase.lessThanOrEqual=" + SMALLER_DAYS_SINCE_PURCHASE
        );
    }

    @Test
    @Transactional
    void getAllIssuesByDaysSincePurchaseIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where daysSincePurchase is less than
        defaultIssueFiltering(
            "daysSincePurchase.lessThan=" + UPDATED_DAYS_SINCE_PURCHASE,
            "daysSincePurchase.lessThan=" + DEFAULT_DAYS_SINCE_PURCHASE
        );
    }

    @Test
    @Transactional
    void getAllIssuesByDaysSincePurchaseIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where daysSincePurchase is greater than
        defaultIssueFiltering(
            "daysSincePurchase.greaterThan=" + SMALLER_DAYS_SINCE_PURCHASE,
            "daysSincePurchase.greaterThan=" + DEFAULT_DAYS_SINCE_PURCHASE
        );
    }

    @Test
    @Transactional
    void getAllIssuesByIsInstallmentPlanIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where isInstallmentPlan equals to
        defaultIssueFiltering(
            "isInstallmentPlan.equals=" + DEFAULT_IS_INSTALLMENT_PLAN,
            "isInstallmentPlan.equals=" + UPDATED_IS_INSTALLMENT_PLAN
        );
    }

    @Test
    @Transactional
    void getAllIssuesByIsInstallmentPlanIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where isInstallmentPlan in
        defaultIssueFiltering(
            "isInstallmentPlan.in=" + DEFAULT_IS_INSTALLMENT_PLAN + "," + UPDATED_IS_INSTALLMENT_PLAN,
            "isInstallmentPlan.in=" + UPDATED_IS_INSTALLMENT_PLAN
        );
    }

    @Test
    @Transactional
    void getAllIssuesByIsInstallmentPlanIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where isInstallmentPlan is not null
        defaultIssueFiltering("isInstallmentPlan.specified=true", "isInstallmentPlan.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentsPaidIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentsPaid equals to
        defaultIssueFiltering(
            "installmentsPaid.equals=" + DEFAULT_INSTALLMENTS_PAID,
            "installmentsPaid.equals=" + UPDATED_INSTALLMENTS_PAID
        );
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentsPaidIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentsPaid in
        defaultIssueFiltering(
            "installmentsPaid.in=" + DEFAULT_INSTALLMENTS_PAID + "," + UPDATED_INSTALLMENTS_PAID,
            "installmentsPaid.in=" + UPDATED_INSTALLMENTS_PAID
        );
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentsPaidIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentsPaid is not null
        defaultIssueFiltering("installmentsPaid.specified=true", "installmentsPaid.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentsPaidIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentsPaid is greater than or equal to
        defaultIssueFiltering(
            "installmentsPaid.greaterThanOrEqual=" + DEFAULT_INSTALLMENTS_PAID,
            "installmentsPaid.greaterThanOrEqual=" + UPDATED_INSTALLMENTS_PAID
        );
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentsPaidIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentsPaid is less than or equal to
        defaultIssueFiltering(
            "installmentsPaid.lessThanOrEqual=" + DEFAULT_INSTALLMENTS_PAID,
            "installmentsPaid.lessThanOrEqual=" + SMALLER_INSTALLMENTS_PAID
        );
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentsPaidIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentsPaid is less than
        defaultIssueFiltering(
            "installmentsPaid.lessThan=" + UPDATED_INSTALLMENTS_PAID,
            "installmentsPaid.lessThan=" + DEFAULT_INSTALLMENTS_PAID
        );
    }

    @Test
    @Transactional
    void getAllIssuesByInstallmentsPaidIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where installmentsPaid is greater than
        defaultIssueFiltering(
            "installmentsPaid.greaterThan=" + SMALLER_INSTALLMENTS_PAID,
            "installmentsPaid.greaterThan=" + DEFAULT_INSTALLMENTS_PAID
        );
    }

    @Test
    @Transactional
    void getAllIssuesByAiRecommendationIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where aiRecommendation equals to
        defaultIssueFiltering(
            "aiRecommendation.equals=" + DEFAULT_AI_RECOMMENDATION,
            "aiRecommendation.equals=" + UPDATED_AI_RECOMMENDATION
        );
    }

    @Test
    @Transactional
    void getAllIssuesByAiRecommendationIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where aiRecommendation in
        defaultIssueFiltering(
            "aiRecommendation.in=" + DEFAULT_AI_RECOMMENDATION + "," + UPDATED_AI_RECOMMENDATION,
            "aiRecommendation.in=" + UPDATED_AI_RECOMMENDATION
        );
    }

    @Test
    @Transactional
    void getAllIssuesByAiRecommendationIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where aiRecommendation is not null
        defaultIssueFiltering("aiRecommendation.specified=true", "aiRecommendation.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByAiConfidenceIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where aiConfidence equals to
        defaultIssueFiltering("aiConfidence.equals=" + DEFAULT_AI_CONFIDENCE, "aiConfidence.equals=" + UPDATED_AI_CONFIDENCE);
    }

    @Test
    @Transactional
    void getAllIssuesByAiConfidenceIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where aiConfidence in
        defaultIssueFiltering(
            "aiConfidence.in=" + DEFAULT_AI_CONFIDENCE + "," + UPDATED_AI_CONFIDENCE,
            "aiConfidence.in=" + UPDATED_AI_CONFIDENCE
        );
    }

    @Test
    @Transactional
    void getAllIssuesByAiConfidenceIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where aiConfidence is not null
        defaultIssueFiltering("aiConfidence.specified=true", "aiConfidence.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByAiConfidenceIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where aiConfidence is greater than or equal to
        defaultIssueFiltering(
            "aiConfidence.greaterThanOrEqual=" + DEFAULT_AI_CONFIDENCE,
            "aiConfidence.greaterThanOrEqual=" + UPDATED_AI_CONFIDENCE
        );
    }

    @Test
    @Transactional
    void getAllIssuesByAiConfidenceIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where aiConfidence is less than or equal to
        defaultIssueFiltering(
            "aiConfidence.lessThanOrEqual=" + DEFAULT_AI_CONFIDENCE,
            "aiConfidence.lessThanOrEqual=" + SMALLER_AI_CONFIDENCE
        );
    }

    @Test
    @Transactional
    void getAllIssuesByAiConfidenceIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where aiConfidence is less than
        defaultIssueFiltering("aiConfidence.lessThan=" + UPDATED_AI_CONFIDENCE, "aiConfidence.lessThan=" + DEFAULT_AI_CONFIDENCE);
    }

    @Test
    @Transactional
    void getAllIssuesByAiConfidenceIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where aiConfidence is greater than
        defaultIssueFiltering("aiConfidence.greaterThan=" + SMALLER_AI_CONFIDENCE, "aiConfidence.greaterThan=" + DEFAULT_AI_CONFIDENCE);
    }

    @Test
    @Transactional
    void getAllIssuesByCreatedAtIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where createdAt equals to
        defaultIssueFiltering("createdAt.equals=" + DEFAULT_CREATED_AT, "createdAt.equals=" + UPDATED_CREATED_AT);
    }

    @Test
    @Transactional
    void getAllIssuesByCreatedAtIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where createdAt in
        defaultIssueFiltering("createdAt.in=" + DEFAULT_CREATED_AT + "," + UPDATED_CREATED_AT, "createdAt.in=" + UPDATED_CREATED_AT);
    }

    @Test
    @Transactional
    void getAllIssuesByCreatedAtIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where createdAt is not null
        defaultIssueFiltering("createdAt.specified=true", "createdAt.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByUpdatedAtIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where updatedAt equals to
        defaultIssueFiltering("updatedAt.equals=" + DEFAULT_UPDATED_AT, "updatedAt.equals=" + UPDATED_UPDATED_AT);
    }

    @Test
    @Transactional
    void getAllIssuesByUpdatedAtIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where updatedAt in
        defaultIssueFiltering("updatedAt.in=" + DEFAULT_UPDATED_AT + "," + UPDATED_UPDATED_AT, "updatedAt.in=" + UPDATED_UPDATED_AT);
    }

    @Test
    @Transactional
    void getAllIssuesByUpdatedAtIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        // Get all the issueList where updatedAt is not null
        defaultIssueFiltering("updatedAt.specified=true", "updatedAt.specified=false");
    }

    @Test
    @Transactional
    void getAllIssuesByDecisionIsEqualToSomething() throws Exception {
        Decision decision;
        if (TestUtil.findAll(em, Decision.class).isEmpty()) {
            issueRepository.saveAndFlush(issue);
            decision = DecisionResourceIT.createEntity();
        } else {
            decision = TestUtil.findAll(em, Decision.class).get(0);
        }
        em.persist(decision);
        em.flush();
        issue.setDecision(decision);
        issueRepository.saveAndFlush(issue);
        Long decisionId = decision.getId();
        // Get all the issueList where decision equals to decisionId
        defaultIssueShouldBeFound("decisionId.equals=" + decisionId);

        // Get all the issueList where decision equals to (decisionId + 1)
        defaultIssueShouldNotBeFound("decisionId.equals=" + (decisionId + 1));
    }

    @Test
    @Transactional
    void getAllIssuesByCustomerIsEqualToSomething() throws Exception {
        Customer customer;
        if (TestUtil.findAll(em, Customer.class).isEmpty()) {
            issueRepository.saveAndFlush(issue);
            customer = CustomerResourceIT.createEntity();
        } else {
            customer = TestUtil.findAll(em, Customer.class).get(0);
        }
        em.persist(customer);
        em.flush();
        issue.setCustomer(customer);
        issueRepository.saveAndFlush(issue);
        Long customerId = customer.getId();
        // Get all the issueList where customer equals to customerId
        defaultIssueShouldBeFound("customerId.equals=" + customerId);

        // Get all the issueList where customer equals to (customerId + 1)
        defaultIssueShouldNotBeFound("customerId.equals=" + (customerId + 1));
    }

    @Test
    @Transactional
    void getAllIssuesByTransactionIsEqualToSomething() throws Exception {
        Transaction transaction;
        if (TestUtil.findAll(em, Transaction.class).isEmpty()) {
            issueRepository.saveAndFlush(issue);
            transaction = TransactionResourceIT.createEntity();
        } else {
            transaction = TestUtil.findAll(em, Transaction.class).get(0);
        }
        em.persist(transaction);
        em.flush();
        issue.setTransaction(transaction);
        issueRepository.saveAndFlush(issue);
        Long transactionId = transaction.getId();
        // Get all the issueList where transaction equals to transactionId
        defaultIssueShouldBeFound("transactionId.equals=" + transactionId);

        // Get all the issueList where transaction equals to (transactionId + 1)
        defaultIssueShouldNotBeFound("transactionId.equals=" + (transactionId + 1));
    }

    private void defaultIssueFiltering(String shouldBeFound, String shouldNotBeFound) throws Exception {
        defaultIssueShouldBeFound(shouldBeFound);
        defaultIssueShouldNotBeFound(shouldNotBeFound);
    }

    /**
     * Executes the search, and checks that the default entity is returned.
     */
    private void defaultIssueShouldBeFound(String filter) throws Exception {
        restIssueMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(issue.getId().intValue())))
            .andExpect(jsonPath("$.[*].externalId").value(hasItem(DEFAULT_EXTERNAL_ID)))
            .andExpect(jsonPath("$.[*].type").value(hasItem(DEFAULT_TYPE.toString())))
            .andExpect(jsonPath("$.[*].status").value(hasItem(DEFAULT_STATUS.toString())))
            .andExpect(jsonPath("$.[*].priority").value(hasItem(DEFAULT_PRIORITY.toString())))
            .andExpect(jsonPath("$.[*].amount").value(hasItem(sameNumber(DEFAULT_AMOUNT))))
            .andExpect(jsonPath("$.[*].merchant").value(hasItem(DEFAULT_MERCHANT)))
            .andExpect(jsonPath("$.[*].errorCode").value(hasItem(DEFAULT_ERROR_CODE)))
            .andExpect(jsonPath("$.[*].autoRetryCount").value(hasItem(DEFAULT_AUTO_RETRY_COUNT)))
            .andExpect(jsonPath("$.[*].isRecurring").value(hasItem(DEFAULT_IS_RECURRING)))
            .andExpect(jsonPath("$.[*].installmentNumber").value(hasItem(DEFAULT_INSTALLMENT_NUMBER)))
            .andExpect(jsonPath("$.[*].installmentsTotal").value(hasItem(DEFAULT_INSTALLMENTS_TOTAL)))
            .andExpect(jsonPath("$.[*].amountDue").value(hasItem(sameNumber(DEFAULT_AMOUNT_DUE))))
            .andExpect(jsonPath("$.[*].daysOverdue").value(hasItem(DEFAULT_DAYS_OVERDUE)))
            .andExpect(jsonPath("$.[*].reason").value(hasItem(DEFAULT_REASON)))
            .andExpect(jsonPath("$.[*].daysSincePurchase").value(hasItem(DEFAULT_DAYS_SINCE_PURCHASE)))
            .andExpect(jsonPath("$.[*].isInstallmentPlan").value(hasItem(DEFAULT_IS_INSTALLMENT_PLAN)))
            .andExpect(jsonPath("$.[*].installmentsPaid").value(hasItem(DEFAULT_INSTALLMENTS_PAID)))
            .andExpect(jsonPath("$.[*].aiRecommendation").value(hasItem(DEFAULT_AI_RECOMMENDATION.toString())))
            .andExpect(jsonPath("$.[*].aiConfidence").value(hasItem(DEFAULT_AI_CONFIDENCE)))
            .andExpect(jsonPath("$.[*].aiReasoning").value(hasItem(DEFAULT_AI_REASONING)))
            .andExpect(jsonPath("$.[*].createdAt").value(hasItem(DEFAULT_CREATED_AT.toString())))
            .andExpect(jsonPath("$.[*].updatedAt").value(hasItem(DEFAULT_UPDATED_AT.toString())));

        // Check, that the count call also returns 1
        restIssueMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("1"));
    }

    /**
     * Executes the search, and checks that the default entity is not returned.
     */
    private void defaultIssueShouldNotBeFound(String filter) throws Exception {
        restIssueMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());

        // Check, that the count call also returns 0
        restIssueMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("0"));
    }

    @Test
    @Transactional
    void getNonExistingIssue() throws Exception {
        // Get the issue
        restIssueMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingIssue() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the issue
        Issue updatedIssue = issueRepository.findById(issue.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedIssue are not directly saved in db
        em.detach(updatedIssue);
        updatedIssue
            .externalId(UPDATED_EXTERNAL_ID)
            .type(UPDATED_TYPE)
            .status(UPDATED_STATUS)
            .priority(UPDATED_PRIORITY)
            .amount(UPDATED_AMOUNT)
            .merchant(UPDATED_MERCHANT)
            .errorCode(UPDATED_ERROR_CODE)
            .autoRetryCount(UPDATED_AUTO_RETRY_COUNT)
            .isRecurring(UPDATED_IS_RECURRING)
            .installmentNumber(UPDATED_INSTALLMENT_NUMBER)
            .installmentsTotal(UPDATED_INSTALLMENTS_TOTAL)
            .amountDue(UPDATED_AMOUNT_DUE)
            .daysOverdue(UPDATED_DAYS_OVERDUE)
            .reason(UPDATED_REASON)
            .daysSincePurchase(UPDATED_DAYS_SINCE_PURCHASE)
            .isInstallmentPlan(UPDATED_IS_INSTALLMENT_PLAN)
            .installmentsPaid(UPDATED_INSTALLMENTS_PAID)
            .aiRecommendation(UPDATED_AI_RECOMMENDATION)
            .aiConfidence(UPDATED_AI_CONFIDENCE)
            .aiReasoning(UPDATED_AI_REASONING)
            .createdAt(UPDATED_CREATED_AT)
            .updatedAt(UPDATED_UPDATED_AT);
        IssueDTO issueDTO = issueMapper.toDto(updatedIssue);

        restIssueMockMvc
            .perform(
                put(ENTITY_API_URL_ID, issueDTO.getId()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(issueDTO))
            )
            .andExpect(status().isOk());

        // Validate the Issue in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedIssueToMatchAllProperties(updatedIssue);
    }

    @Test
    @Transactional
    void putNonExistingIssue() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        issue.setId(longCount.incrementAndGet());

        // Create the Issue
        IssueDTO issueDTO = issueMapper.toDto(issue);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restIssueMockMvc
            .perform(
                put(ENTITY_API_URL_ID, issueDTO.getId()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(issueDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Issue in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchIssue() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        issue.setId(longCount.incrementAndGet());

        // Create the Issue
        IssueDTO issueDTO = issueMapper.toDto(issue);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restIssueMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(issueDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Issue in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamIssue() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        issue.setId(longCount.incrementAndGet());

        // Create the Issue
        IssueDTO issueDTO = issueMapper.toDto(issue);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restIssueMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(issueDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Issue in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateIssueWithPatch() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the issue using partial update
        Issue partialUpdatedIssue = new Issue();
        partialUpdatedIssue.setId(issue.getId());

        partialUpdatedIssue
            .externalId(UPDATED_EXTERNAL_ID)
            .status(UPDATED_STATUS)
            .errorCode(UPDATED_ERROR_CODE)
            .isRecurring(UPDATED_IS_RECURRING)
            .installmentNumber(UPDATED_INSTALLMENT_NUMBER)
            .installmentsTotal(UPDATED_INSTALLMENTS_TOTAL)
            .amountDue(UPDATED_AMOUNT_DUE)
            .reason(UPDATED_REASON)
            .installmentsPaid(UPDATED_INSTALLMENTS_PAID)
            .aiConfidence(UPDATED_AI_CONFIDENCE)
            .aiReasoning(UPDATED_AI_REASONING);

        restIssueMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedIssue.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedIssue))
            )
            .andExpect(status().isOk());

        // Validate the Issue in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertIssueUpdatableFieldsEquals(createUpdateProxyForBean(partialUpdatedIssue, issue), getPersistedIssue(issue));
    }

    @Test
    @Transactional
    void fullUpdateIssueWithPatch() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the issue using partial update
        Issue partialUpdatedIssue = new Issue();
        partialUpdatedIssue.setId(issue.getId());

        partialUpdatedIssue
            .externalId(UPDATED_EXTERNAL_ID)
            .type(UPDATED_TYPE)
            .status(UPDATED_STATUS)
            .priority(UPDATED_PRIORITY)
            .amount(UPDATED_AMOUNT)
            .merchant(UPDATED_MERCHANT)
            .errorCode(UPDATED_ERROR_CODE)
            .autoRetryCount(UPDATED_AUTO_RETRY_COUNT)
            .isRecurring(UPDATED_IS_RECURRING)
            .installmentNumber(UPDATED_INSTALLMENT_NUMBER)
            .installmentsTotal(UPDATED_INSTALLMENTS_TOTAL)
            .amountDue(UPDATED_AMOUNT_DUE)
            .daysOverdue(UPDATED_DAYS_OVERDUE)
            .reason(UPDATED_REASON)
            .daysSincePurchase(UPDATED_DAYS_SINCE_PURCHASE)
            .isInstallmentPlan(UPDATED_IS_INSTALLMENT_PLAN)
            .installmentsPaid(UPDATED_INSTALLMENTS_PAID)
            .aiRecommendation(UPDATED_AI_RECOMMENDATION)
            .aiConfidence(UPDATED_AI_CONFIDENCE)
            .aiReasoning(UPDATED_AI_REASONING)
            .createdAt(UPDATED_CREATED_AT)
            .updatedAt(UPDATED_UPDATED_AT);

        restIssueMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedIssue.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedIssue))
            )
            .andExpect(status().isOk());

        // Validate the Issue in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertIssueUpdatableFieldsEquals(partialUpdatedIssue, getPersistedIssue(partialUpdatedIssue));
    }

    @Test
    @Transactional
    void patchNonExistingIssue() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        issue.setId(longCount.incrementAndGet());

        // Create the Issue
        IssueDTO issueDTO = issueMapper.toDto(issue);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restIssueMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, issueDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(issueDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Issue in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchIssue() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        issue.setId(longCount.incrementAndGet());

        // Create the Issue
        IssueDTO issueDTO = issueMapper.toDto(issue);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restIssueMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(issueDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Issue in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamIssue() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        issue.setId(longCount.incrementAndGet());

        // Create the Issue
        IssueDTO issueDTO = issueMapper.toDto(issue);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restIssueMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(issueDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Issue in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteIssue() throws Exception {
        // Initialize the database
        insertedIssue = issueRepository.saveAndFlush(issue);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the issue
        restIssueMockMvc
            .perform(delete(ENTITY_API_URL_ID, issue.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return issueRepository.count();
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

    protected Issue getPersistedIssue(Issue issue) {
        return issueRepository.findById(issue.getId()).orElseThrow();
    }

    protected void assertPersistedIssueToMatchAllProperties(Issue expectedIssue) {
        assertIssueAllPropertiesEquals(expectedIssue, getPersistedIssue(expectedIssue));
    }

    protected void assertPersistedIssueToMatchUpdatableProperties(Issue expectedIssue) {
        assertIssueAllUpdatablePropertiesEquals(expectedIssue, getPersistedIssue(expectedIssue));
    }
}
