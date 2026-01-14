package com.brevy.payments.web.rest;

import static com.brevy.payments.domain.CustomerAsserts.*;
import static com.brevy.payments.web.rest.TestUtil.createUpdateProxyForBean;
import static com.brevy.payments.web.rest.TestUtil.sameNumber;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.brevy.payments.IntegrationTest;
import com.brevy.payments.domain.Customer;
import com.brevy.payments.domain.enumeration.RiskScore;
import com.brevy.payments.repository.CustomerRepository;
import com.brevy.payments.service.dto.CustomerDTO;
import com.brevy.payments.service.mapper.CustomerMapper;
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
 * Integration tests for the {@link CustomerResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class CustomerResourceIT {

    private static final String DEFAULT_EXTERNAL_ID = "AAAAAAAAAA";
    private static final String UPDATED_EXTERNAL_ID = "BBBBBBBBBB";

    private static final String DEFAULT_EMAIL = "AAAAAAAAAA";
    private static final String UPDATED_EMAIL = "BBBBBBBBBB";

    private static final String DEFAULT_NAME = "AAAAAAAAAA";
    private static final String UPDATED_NAME = "BBBBBBBBBB";

    private static final LocalDate DEFAULT_ACCOUNT_CREATED = LocalDate.ofEpochDay(0L);
    private static final LocalDate UPDATED_ACCOUNT_CREATED = LocalDate.now(ZoneId.systemDefault());
    private static final LocalDate SMALLER_ACCOUNT_CREATED = LocalDate.ofEpochDay(-1L);

    private static final Integer DEFAULT_LIFETIME_TRANSACTIONS = 1;
    private static final Integer UPDATED_LIFETIME_TRANSACTIONS = 2;
    private static final Integer SMALLER_LIFETIME_TRANSACTIONS = 1 - 1;

    private static final BigDecimal DEFAULT_LIFETIME_SPEND = new BigDecimal(1);
    private static final BigDecimal UPDATED_LIFETIME_SPEND = new BigDecimal(2);
    private static final BigDecimal SMALLER_LIFETIME_SPEND = new BigDecimal(1 - 1);

    private static final Integer DEFAULT_SUCCESSFUL_PAYMENTS = 1;
    private static final Integer UPDATED_SUCCESSFUL_PAYMENTS = 2;
    private static final Integer SMALLER_SUCCESSFUL_PAYMENTS = 1 - 1;

    private static final Integer DEFAULT_FAILED_PAYMENTS = 1;
    private static final Integer UPDATED_FAILED_PAYMENTS = 2;
    private static final Integer SMALLER_FAILED_PAYMENTS = 1 - 1;

    private static final Integer DEFAULT_DISPUTES_FILED = 1;
    private static final Integer UPDATED_DISPUTES_FILED = 2;
    private static final Integer SMALLER_DISPUTES_FILED = 1 - 1;

    private static final Integer DEFAULT_DISPUTES_WON = 1;
    private static final Integer UPDATED_DISPUTES_WON = 2;
    private static final Integer SMALLER_DISPUTES_WON = 1 - 1;

    private static final Integer DEFAULT_CURRENT_INSTALLMENT_PLANS = 1;
    private static final Integer UPDATED_CURRENT_INSTALLMENT_PLANS = 2;
    private static final Integer SMALLER_CURRENT_INSTALLMENT_PLANS = 1 - 1;

    private static final RiskScore DEFAULT_RISK_SCORE = RiskScore.LOW;
    private static final RiskScore UPDATED_RISK_SCORE = RiskScore.MEDIUM;

    private static final String DEFAULT_NOTES = "AAAAAAAAAA";
    private static final String UPDATED_NOTES = "BBBBBBBBBB";

    private static final String ENTITY_API_URL = "/api/customers";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static Random random = new Random();
    private static AtomicLong longCount = new AtomicLong(random.nextInt() + (2L * Integer.MAX_VALUE));

    @Autowired
    private ObjectMapper om;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private CustomerMapper customerMapper;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restCustomerMockMvc;

    private Customer customer;

    private Customer insertedCustomer;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Customer createEntity() {
        return new Customer()
            .externalId(DEFAULT_EXTERNAL_ID)
            .email(DEFAULT_EMAIL)
            .name(DEFAULT_NAME)
            .accountCreated(DEFAULT_ACCOUNT_CREATED)
            .lifetimeTransactions(DEFAULT_LIFETIME_TRANSACTIONS)
            .lifetimeSpend(DEFAULT_LIFETIME_SPEND)
            .successfulPayments(DEFAULT_SUCCESSFUL_PAYMENTS)
            .failedPayments(DEFAULT_FAILED_PAYMENTS)
            .disputesFiled(DEFAULT_DISPUTES_FILED)
            .disputesWon(DEFAULT_DISPUTES_WON)
            .currentInstallmentPlans(DEFAULT_CURRENT_INSTALLMENT_PLANS)
            .riskScore(DEFAULT_RISK_SCORE)
            .notes(DEFAULT_NOTES);
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Customer createUpdatedEntity() {
        return new Customer()
            .externalId(UPDATED_EXTERNAL_ID)
            .email(UPDATED_EMAIL)
            .name(UPDATED_NAME)
            .accountCreated(UPDATED_ACCOUNT_CREATED)
            .lifetimeTransactions(UPDATED_LIFETIME_TRANSACTIONS)
            .lifetimeSpend(UPDATED_LIFETIME_SPEND)
            .successfulPayments(UPDATED_SUCCESSFUL_PAYMENTS)
            .failedPayments(UPDATED_FAILED_PAYMENTS)
            .disputesFiled(UPDATED_DISPUTES_FILED)
            .disputesWon(UPDATED_DISPUTES_WON)
            .currentInstallmentPlans(UPDATED_CURRENT_INSTALLMENT_PLANS)
            .riskScore(UPDATED_RISK_SCORE)
            .notes(UPDATED_NOTES);
    }

    @BeforeEach
    void initTest() {
        customer = createEntity();
    }

    @AfterEach
    void cleanup() {
        if (insertedCustomer != null) {
            customerRepository.delete(insertedCustomer);
            insertedCustomer = null;
        }
    }

    @Test
    @Transactional
    void createCustomer() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the Customer
        CustomerDTO customerDTO = customerMapper.toDto(customer);
        var returnedCustomerDTO = om.readValue(
            restCustomerMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(customerDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            CustomerDTO.class
        );

        // Validate the Customer in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedCustomer = customerMapper.toEntity(returnedCustomerDTO);
        assertCustomerUpdatableFieldsEquals(returnedCustomer, getPersistedCustomer(returnedCustomer));

        insertedCustomer = returnedCustomer;
    }

    @Test
    @Transactional
    void createCustomerWithExistingId() throws Exception {
        // Create the Customer with an existing ID
        customer.setId(1L);
        CustomerDTO customerDTO = customerMapper.toDto(customer);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restCustomerMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(customerDTO)))
            .andExpect(status().isBadRequest());

        // Validate the Customer in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkExternalIdIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        customer.setExternalId(null);

        // Create the Customer, which fails.
        CustomerDTO customerDTO = customerMapper.toDto(customer);

        restCustomerMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(customerDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkEmailIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        customer.setEmail(null);

        // Create the Customer, which fails.
        CustomerDTO customerDTO = customerMapper.toDto(customer);

        restCustomerMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(customerDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllCustomers() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList
        restCustomerMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(customer.getId().intValue())))
            .andExpect(jsonPath("$.[*].externalId").value(hasItem(DEFAULT_EXTERNAL_ID)))
            .andExpect(jsonPath("$.[*].email").value(hasItem(DEFAULT_EMAIL)))
            .andExpect(jsonPath("$.[*].name").value(hasItem(DEFAULT_NAME)))
            .andExpect(jsonPath("$.[*].accountCreated").value(hasItem(DEFAULT_ACCOUNT_CREATED.toString())))
            .andExpect(jsonPath("$.[*].lifetimeTransactions").value(hasItem(DEFAULT_LIFETIME_TRANSACTIONS)))
            .andExpect(jsonPath("$.[*].lifetimeSpend").value(hasItem(sameNumber(DEFAULT_LIFETIME_SPEND))))
            .andExpect(jsonPath("$.[*].successfulPayments").value(hasItem(DEFAULT_SUCCESSFUL_PAYMENTS)))
            .andExpect(jsonPath("$.[*].failedPayments").value(hasItem(DEFAULT_FAILED_PAYMENTS)))
            .andExpect(jsonPath("$.[*].disputesFiled").value(hasItem(DEFAULT_DISPUTES_FILED)))
            .andExpect(jsonPath("$.[*].disputesWon").value(hasItem(DEFAULT_DISPUTES_WON)))
            .andExpect(jsonPath("$.[*].currentInstallmentPlans").value(hasItem(DEFAULT_CURRENT_INSTALLMENT_PLANS)))
            .andExpect(jsonPath("$.[*].riskScore").value(hasItem(DEFAULT_RISK_SCORE.toString())))
            .andExpect(jsonPath("$.[*].notes").value(hasItem(DEFAULT_NOTES)));
    }

    @Test
    @Transactional
    void getCustomer() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get the customer
        restCustomerMockMvc
            .perform(get(ENTITY_API_URL_ID, customer.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(customer.getId().intValue()))
            .andExpect(jsonPath("$.externalId").value(DEFAULT_EXTERNAL_ID))
            .andExpect(jsonPath("$.email").value(DEFAULT_EMAIL))
            .andExpect(jsonPath("$.name").value(DEFAULT_NAME))
            .andExpect(jsonPath("$.accountCreated").value(DEFAULT_ACCOUNT_CREATED.toString()))
            .andExpect(jsonPath("$.lifetimeTransactions").value(DEFAULT_LIFETIME_TRANSACTIONS))
            .andExpect(jsonPath("$.lifetimeSpend").value(sameNumber(DEFAULT_LIFETIME_SPEND)))
            .andExpect(jsonPath("$.successfulPayments").value(DEFAULT_SUCCESSFUL_PAYMENTS))
            .andExpect(jsonPath("$.failedPayments").value(DEFAULT_FAILED_PAYMENTS))
            .andExpect(jsonPath("$.disputesFiled").value(DEFAULT_DISPUTES_FILED))
            .andExpect(jsonPath("$.disputesWon").value(DEFAULT_DISPUTES_WON))
            .andExpect(jsonPath("$.currentInstallmentPlans").value(DEFAULT_CURRENT_INSTALLMENT_PLANS))
            .andExpect(jsonPath("$.riskScore").value(DEFAULT_RISK_SCORE.toString()))
            .andExpect(jsonPath("$.notes").value(DEFAULT_NOTES));
    }

    @Test
    @Transactional
    void getCustomersByIdFiltering() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        Long id = customer.getId();

        defaultCustomerFiltering("id.equals=" + id, "id.notEquals=" + id);

        defaultCustomerFiltering("id.greaterThanOrEqual=" + id, "id.greaterThan=" + id);

        defaultCustomerFiltering("id.lessThanOrEqual=" + id, "id.lessThan=" + id);
    }

    @Test
    @Transactional
    void getAllCustomersByExternalIdIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where externalId equals to
        defaultCustomerFiltering("externalId.equals=" + DEFAULT_EXTERNAL_ID, "externalId.equals=" + UPDATED_EXTERNAL_ID);
    }

    @Test
    @Transactional
    void getAllCustomersByExternalIdIsInShouldWork() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where externalId in
        defaultCustomerFiltering(
            "externalId.in=" + DEFAULT_EXTERNAL_ID + "," + UPDATED_EXTERNAL_ID,
            "externalId.in=" + UPDATED_EXTERNAL_ID
        );
    }

    @Test
    @Transactional
    void getAllCustomersByExternalIdIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where externalId is not null
        defaultCustomerFiltering("externalId.specified=true", "externalId.specified=false");
    }

    @Test
    @Transactional
    void getAllCustomersByExternalIdContainsSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where externalId contains
        defaultCustomerFiltering("externalId.contains=" + DEFAULT_EXTERNAL_ID, "externalId.contains=" + UPDATED_EXTERNAL_ID);
    }

    @Test
    @Transactional
    void getAllCustomersByExternalIdNotContainsSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where externalId does not contain
        defaultCustomerFiltering("externalId.doesNotContain=" + UPDATED_EXTERNAL_ID, "externalId.doesNotContain=" + DEFAULT_EXTERNAL_ID);
    }

    @Test
    @Transactional
    void getAllCustomersByEmailIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where email equals to
        defaultCustomerFiltering("email.equals=" + DEFAULT_EMAIL, "email.equals=" + UPDATED_EMAIL);
    }

    @Test
    @Transactional
    void getAllCustomersByEmailIsInShouldWork() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where email in
        defaultCustomerFiltering("email.in=" + DEFAULT_EMAIL + "," + UPDATED_EMAIL, "email.in=" + UPDATED_EMAIL);
    }

    @Test
    @Transactional
    void getAllCustomersByEmailIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where email is not null
        defaultCustomerFiltering("email.specified=true", "email.specified=false");
    }

    @Test
    @Transactional
    void getAllCustomersByEmailContainsSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where email contains
        defaultCustomerFiltering("email.contains=" + DEFAULT_EMAIL, "email.contains=" + UPDATED_EMAIL);
    }

    @Test
    @Transactional
    void getAllCustomersByEmailNotContainsSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where email does not contain
        defaultCustomerFiltering("email.doesNotContain=" + UPDATED_EMAIL, "email.doesNotContain=" + DEFAULT_EMAIL);
    }

    @Test
    @Transactional
    void getAllCustomersByNameIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where name equals to
        defaultCustomerFiltering("name.equals=" + DEFAULT_NAME, "name.equals=" + UPDATED_NAME);
    }

    @Test
    @Transactional
    void getAllCustomersByNameIsInShouldWork() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where name in
        defaultCustomerFiltering("name.in=" + DEFAULT_NAME + "," + UPDATED_NAME, "name.in=" + UPDATED_NAME);
    }

    @Test
    @Transactional
    void getAllCustomersByNameIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where name is not null
        defaultCustomerFiltering("name.specified=true", "name.specified=false");
    }

    @Test
    @Transactional
    void getAllCustomersByNameContainsSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where name contains
        defaultCustomerFiltering("name.contains=" + DEFAULT_NAME, "name.contains=" + UPDATED_NAME);
    }

    @Test
    @Transactional
    void getAllCustomersByNameNotContainsSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where name does not contain
        defaultCustomerFiltering("name.doesNotContain=" + UPDATED_NAME, "name.doesNotContain=" + DEFAULT_NAME);
    }

    @Test
    @Transactional
    void getAllCustomersByAccountCreatedIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where accountCreated equals to
        defaultCustomerFiltering("accountCreated.equals=" + DEFAULT_ACCOUNT_CREATED, "accountCreated.equals=" + UPDATED_ACCOUNT_CREATED);
    }

    @Test
    @Transactional
    void getAllCustomersByAccountCreatedIsInShouldWork() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where accountCreated in
        defaultCustomerFiltering(
            "accountCreated.in=" + DEFAULT_ACCOUNT_CREATED + "," + UPDATED_ACCOUNT_CREATED,
            "accountCreated.in=" + UPDATED_ACCOUNT_CREATED
        );
    }

    @Test
    @Transactional
    void getAllCustomersByAccountCreatedIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where accountCreated is not null
        defaultCustomerFiltering("accountCreated.specified=true", "accountCreated.specified=false");
    }

    @Test
    @Transactional
    void getAllCustomersByAccountCreatedIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where accountCreated is greater than or equal to
        defaultCustomerFiltering(
            "accountCreated.greaterThanOrEqual=" + DEFAULT_ACCOUNT_CREATED,
            "accountCreated.greaterThanOrEqual=" + UPDATED_ACCOUNT_CREATED
        );
    }

    @Test
    @Transactional
    void getAllCustomersByAccountCreatedIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where accountCreated is less than or equal to
        defaultCustomerFiltering(
            "accountCreated.lessThanOrEqual=" + DEFAULT_ACCOUNT_CREATED,
            "accountCreated.lessThanOrEqual=" + SMALLER_ACCOUNT_CREATED
        );
    }

    @Test
    @Transactional
    void getAllCustomersByAccountCreatedIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where accountCreated is less than
        defaultCustomerFiltering(
            "accountCreated.lessThan=" + UPDATED_ACCOUNT_CREATED,
            "accountCreated.lessThan=" + DEFAULT_ACCOUNT_CREATED
        );
    }

    @Test
    @Transactional
    void getAllCustomersByAccountCreatedIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where accountCreated is greater than
        defaultCustomerFiltering(
            "accountCreated.greaterThan=" + SMALLER_ACCOUNT_CREATED,
            "accountCreated.greaterThan=" + DEFAULT_ACCOUNT_CREATED
        );
    }

    @Test
    @Transactional
    void getAllCustomersByLifetimeTransactionsIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where lifetimeTransactions equals to
        defaultCustomerFiltering(
            "lifetimeTransactions.equals=" + DEFAULT_LIFETIME_TRANSACTIONS,
            "lifetimeTransactions.equals=" + UPDATED_LIFETIME_TRANSACTIONS
        );
    }

    @Test
    @Transactional
    void getAllCustomersByLifetimeTransactionsIsInShouldWork() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where lifetimeTransactions in
        defaultCustomerFiltering(
            "lifetimeTransactions.in=" + DEFAULT_LIFETIME_TRANSACTIONS + "," + UPDATED_LIFETIME_TRANSACTIONS,
            "lifetimeTransactions.in=" + UPDATED_LIFETIME_TRANSACTIONS
        );
    }

    @Test
    @Transactional
    void getAllCustomersByLifetimeTransactionsIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where lifetimeTransactions is not null
        defaultCustomerFiltering("lifetimeTransactions.specified=true", "lifetimeTransactions.specified=false");
    }

    @Test
    @Transactional
    void getAllCustomersByLifetimeTransactionsIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where lifetimeTransactions is greater than or equal to
        defaultCustomerFiltering(
            "lifetimeTransactions.greaterThanOrEqual=" + DEFAULT_LIFETIME_TRANSACTIONS,
            "lifetimeTransactions.greaterThanOrEqual=" + UPDATED_LIFETIME_TRANSACTIONS
        );
    }

    @Test
    @Transactional
    void getAllCustomersByLifetimeTransactionsIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where lifetimeTransactions is less than or equal to
        defaultCustomerFiltering(
            "lifetimeTransactions.lessThanOrEqual=" + DEFAULT_LIFETIME_TRANSACTIONS,
            "lifetimeTransactions.lessThanOrEqual=" + SMALLER_LIFETIME_TRANSACTIONS
        );
    }

    @Test
    @Transactional
    void getAllCustomersByLifetimeTransactionsIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where lifetimeTransactions is less than
        defaultCustomerFiltering(
            "lifetimeTransactions.lessThan=" + UPDATED_LIFETIME_TRANSACTIONS,
            "lifetimeTransactions.lessThan=" + DEFAULT_LIFETIME_TRANSACTIONS
        );
    }

    @Test
    @Transactional
    void getAllCustomersByLifetimeTransactionsIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where lifetimeTransactions is greater than
        defaultCustomerFiltering(
            "lifetimeTransactions.greaterThan=" + SMALLER_LIFETIME_TRANSACTIONS,
            "lifetimeTransactions.greaterThan=" + DEFAULT_LIFETIME_TRANSACTIONS
        );
    }

    @Test
    @Transactional
    void getAllCustomersByLifetimeSpendIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where lifetimeSpend equals to
        defaultCustomerFiltering("lifetimeSpend.equals=" + DEFAULT_LIFETIME_SPEND, "lifetimeSpend.equals=" + UPDATED_LIFETIME_SPEND);
    }

    @Test
    @Transactional
    void getAllCustomersByLifetimeSpendIsInShouldWork() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where lifetimeSpend in
        defaultCustomerFiltering(
            "lifetimeSpend.in=" + DEFAULT_LIFETIME_SPEND + "," + UPDATED_LIFETIME_SPEND,
            "lifetimeSpend.in=" + UPDATED_LIFETIME_SPEND
        );
    }

    @Test
    @Transactional
    void getAllCustomersByLifetimeSpendIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where lifetimeSpend is not null
        defaultCustomerFiltering("lifetimeSpend.specified=true", "lifetimeSpend.specified=false");
    }

    @Test
    @Transactional
    void getAllCustomersByLifetimeSpendIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where lifetimeSpend is greater than or equal to
        defaultCustomerFiltering(
            "lifetimeSpend.greaterThanOrEqual=" + DEFAULT_LIFETIME_SPEND,
            "lifetimeSpend.greaterThanOrEqual=" + UPDATED_LIFETIME_SPEND
        );
    }

    @Test
    @Transactional
    void getAllCustomersByLifetimeSpendIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where lifetimeSpend is less than or equal to
        defaultCustomerFiltering(
            "lifetimeSpend.lessThanOrEqual=" + DEFAULT_LIFETIME_SPEND,
            "lifetimeSpend.lessThanOrEqual=" + SMALLER_LIFETIME_SPEND
        );
    }

    @Test
    @Transactional
    void getAllCustomersByLifetimeSpendIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where lifetimeSpend is less than
        defaultCustomerFiltering("lifetimeSpend.lessThan=" + UPDATED_LIFETIME_SPEND, "lifetimeSpend.lessThan=" + DEFAULT_LIFETIME_SPEND);
    }

    @Test
    @Transactional
    void getAllCustomersByLifetimeSpendIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where lifetimeSpend is greater than
        defaultCustomerFiltering(
            "lifetimeSpend.greaterThan=" + SMALLER_LIFETIME_SPEND,
            "lifetimeSpend.greaterThan=" + DEFAULT_LIFETIME_SPEND
        );
    }

    @Test
    @Transactional
    void getAllCustomersBySuccessfulPaymentsIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where successfulPayments equals to
        defaultCustomerFiltering(
            "successfulPayments.equals=" + DEFAULT_SUCCESSFUL_PAYMENTS,
            "successfulPayments.equals=" + UPDATED_SUCCESSFUL_PAYMENTS
        );
    }

    @Test
    @Transactional
    void getAllCustomersBySuccessfulPaymentsIsInShouldWork() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where successfulPayments in
        defaultCustomerFiltering(
            "successfulPayments.in=" + DEFAULT_SUCCESSFUL_PAYMENTS + "," + UPDATED_SUCCESSFUL_PAYMENTS,
            "successfulPayments.in=" + UPDATED_SUCCESSFUL_PAYMENTS
        );
    }

    @Test
    @Transactional
    void getAllCustomersBySuccessfulPaymentsIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where successfulPayments is not null
        defaultCustomerFiltering("successfulPayments.specified=true", "successfulPayments.specified=false");
    }

    @Test
    @Transactional
    void getAllCustomersBySuccessfulPaymentsIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where successfulPayments is greater than or equal to
        defaultCustomerFiltering(
            "successfulPayments.greaterThanOrEqual=" + DEFAULT_SUCCESSFUL_PAYMENTS,
            "successfulPayments.greaterThanOrEqual=" + UPDATED_SUCCESSFUL_PAYMENTS
        );
    }

    @Test
    @Transactional
    void getAllCustomersBySuccessfulPaymentsIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where successfulPayments is less than or equal to
        defaultCustomerFiltering(
            "successfulPayments.lessThanOrEqual=" + DEFAULT_SUCCESSFUL_PAYMENTS,
            "successfulPayments.lessThanOrEqual=" + SMALLER_SUCCESSFUL_PAYMENTS
        );
    }

    @Test
    @Transactional
    void getAllCustomersBySuccessfulPaymentsIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where successfulPayments is less than
        defaultCustomerFiltering(
            "successfulPayments.lessThan=" + UPDATED_SUCCESSFUL_PAYMENTS,
            "successfulPayments.lessThan=" + DEFAULT_SUCCESSFUL_PAYMENTS
        );
    }

    @Test
    @Transactional
    void getAllCustomersBySuccessfulPaymentsIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where successfulPayments is greater than
        defaultCustomerFiltering(
            "successfulPayments.greaterThan=" + SMALLER_SUCCESSFUL_PAYMENTS,
            "successfulPayments.greaterThan=" + DEFAULT_SUCCESSFUL_PAYMENTS
        );
    }

    @Test
    @Transactional
    void getAllCustomersByFailedPaymentsIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where failedPayments equals to
        defaultCustomerFiltering("failedPayments.equals=" + DEFAULT_FAILED_PAYMENTS, "failedPayments.equals=" + UPDATED_FAILED_PAYMENTS);
    }

    @Test
    @Transactional
    void getAllCustomersByFailedPaymentsIsInShouldWork() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where failedPayments in
        defaultCustomerFiltering(
            "failedPayments.in=" + DEFAULT_FAILED_PAYMENTS + "," + UPDATED_FAILED_PAYMENTS,
            "failedPayments.in=" + UPDATED_FAILED_PAYMENTS
        );
    }

    @Test
    @Transactional
    void getAllCustomersByFailedPaymentsIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where failedPayments is not null
        defaultCustomerFiltering("failedPayments.specified=true", "failedPayments.specified=false");
    }

    @Test
    @Transactional
    void getAllCustomersByFailedPaymentsIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where failedPayments is greater than or equal to
        defaultCustomerFiltering(
            "failedPayments.greaterThanOrEqual=" + DEFAULT_FAILED_PAYMENTS,
            "failedPayments.greaterThanOrEqual=" + UPDATED_FAILED_PAYMENTS
        );
    }

    @Test
    @Transactional
    void getAllCustomersByFailedPaymentsIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where failedPayments is less than or equal to
        defaultCustomerFiltering(
            "failedPayments.lessThanOrEqual=" + DEFAULT_FAILED_PAYMENTS,
            "failedPayments.lessThanOrEqual=" + SMALLER_FAILED_PAYMENTS
        );
    }

    @Test
    @Transactional
    void getAllCustomersByFailedPaymentsIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where failedPayments is less than
        defaultCustomerFiltering(
            "failedPayments.lessThan=" + UPDATED_FAILED_PAYMENTS,
            "failedPayments.lessThan=" + DEFAULT_FAILED_PAYMENTS
        );
    }

    @Test
    @Transactional
    void getAllCustomersByFailedPaymentsIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where failedPayments is greater than
        defaultCustomerFiltering(
            "failedPayments.greaterThan=" + SMALLER_FAILED_PAYMENTS,
            "failedPayments.greaterThan=" + DEFAULT_FAILED_PAYMENTS
        );
    }

    @Test
    @Transactional
    void getAllCustomersByDisputesFiledIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where disputesFiled equals to
        defaultCustomerFiltering("disputesFiled.equals=" + DEFAULT_DISPUTES_FILED, "disputesFiled.equals=" + UPDATED_DISPUTES_FILED);
    }

    @Test
    @Transactional
    void getAllCustomersByDisputesFiledIsInShouldWork() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where disputesFiled in
        defaultCustomerFiltering(
            "disputesFiled.in=" + DEFAULT_DISPUTES_FILED + "," + UPDATED_DISPUTES_FILED,
            "disputesFiled.in=" + UPDATED_DISPUTES_FILED
        );
    }

    @Test
    @Transactional
    void getAllCustomersByDisputesFiledIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where disputesFiled is not null
        defaultCustomerFiltering("disputesFiled.specified=true", "disputesFiled.specified=false");
    }

    @Test
    @Transactional
    void getAllCustomersByDisputesFiledIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where disputesFiled is greater than or equal to
        defaultCustomerFiltering(
            "disputesFiled.greaterThanOrEqual=" + DEFAULT_DISPUTES_FILED,
            "disputesFiled.greaterThanOrEqual=" + UPDATED_DISPUTES_FILED
        );
    }

    @Test
    @Transactional
    void getAllCustomersByDisputesFiledIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where disputesFiled is less than or equal to
        defaultCustomerFiltering(
            "disputesFiled.lessThanOrEqual=" + DEFAULT_DISPUTES_FILED,
            "disputesFiled.lessThanOrEqual=" + SMALLER_DISPUTES_FILED
        );
    }

    @Test
    @Transactional
    void getAllCustomersByDisputesFiledIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where disputesFiled is less than
        defaultCustomerFiltering("disputesFiled.lessThan=" + UPDATED_DISPUTES_FILED, "disputesFiled.lessThan=" + DEFAULT_DISPUTES_FILED);
    }

    @Test
    @Transactional
    void getAllCustomersByDisputesFiledIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where disputesFiled is greater than
        defaultCustomerFiltering(
            "disputesFiled.greaterThan=" + SMALLER_DISPUTES_FILED,
            "disputesFiled.greaterThan=" + DEFAULT_DISPUTES_FILED
        );
    }

    @Test
    @Transactional
    void getAllCustomersByDisputesWonIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where disputesWon equals to
        defaultCustomerFiltering("disputesWon.equals=" + DEFAULT_DISPUTES_WON, "disputesWon.equals=" + UPDATED_DISPUTES_WON);
    }

    @Test
    @Transactional
    void getAllCustomersByDisputesWonIsInShouldWork() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where disputesWon in
        defaultCustomerFiltering(
            "disputesWon.in=" + DEFAULT_DISPUTES_WON + "," + UPDATED_DISPUTES_WON,
            "disputesWon.in=" + UPDATED_DISPUTES_WON
        );
    }

    @Test
    @Transactional
    void getAllCustomersByDisputesWonIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where disputesWon is not null
        defaultCustomerFiltering("disputesWon.specified=true", "disputesWon.specified=false");
    }

    @Test
    @Transactional
    void getAllCustomersByDisputesWonIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where disputesWon is greater than or equal to
        defaultCustomerFiltering(
            "disputesWon.greaterThanOrEqual=" + DEFAULT_DISPUTES_WON,
            "disputesWon.greaterThanOrEqual=" + UPDATED_DISPUTES_WON
        );
    }

    @Test
    @Transactional
    void getAllCustomersByDisputesWonIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where disputesWon is less than or equal to
        defaultCustomerFiltering(
            "disputesWon.lessThanOrEqual=" + DEFAULT_DISPUTES_WON,
            "disputesWon.lessThanOrEqual=" + SMALLER_DISPUTES_WON
        );
    }

    @Test
    @Transactional
    void getAllCustomersByDisputesWonIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where disputesWon is less than
        defaultCustomerFiltering("disputesWon.lessThan=" + UPDATED_DISPUTES_WON, "disputesWon.lessThan=" + DEFAULT_DISPUTES_WON);
    }

    @Test
    @Transactional
    void getAllCustomersByDisputesWonIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where disputesWon is greater than
        defaultCustomerFiltering("disputesWon.greaterThan=" + SMALLER_DISPUTES_WON, "disputesWon.greaterThan=" + DEFAULT_DISPUTES_WON);
    }

    @Test
    @Transactional
    void getAllCustomersByCurrentInstallmentPlansIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where currentInstallmentPlans equals to
        defaultCustomerFiltering(
            "currentInstallmentPlans.equals=" + DEFAULT_CURRENT_INSTALLMENT_PLANS,
            "currentInstallmentPlans.equals=" + UPDATED_CURRENT_INSTALLMENT_PLANS
        );
    }

    @Test
    @Transactional
    void getAllCustomersByCurrentInstallmentPlansIsInShouldWork() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where currentInstallmentPlans in
        defaultCustomerFiltering(
            "currentInstallmentPlans.in=" + DEFAULT_CURRENT_INSTALLMENT_PLANS + "," + UPDATED_CURRENT_INSTALLMENT_PLANS,
            "currentInstallmentPlans.in=" + UPDATED_CURRENT_INSTALLMENT_PLANS
        );
    }

    @Test
    @Transactional
    void getAllCustomersByCurrentInstallmentPlansIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where currentInstallmentPlans is not null
        defaultCustomerFiltering("currentInstallmentPlans.specified=true", "currentInstallmentPlans.specified=false");
    }

    @Test
    @Transactional
    void getAllCustomersByCurrentInstallmentPlansIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where currentInstallmentPlans is greater than or equal to
        defaultCustomerFiltering(
            "currentInstallmentPlans.greaterThanOrEqual=" + DEFAULT_CURRENT_INSTALLMENT_PLANS,
            "currentInstallmentPlans.greaterThanOrEqual=" + UPDATED_CURRENT_INSTALLMENT_PLANS
        );
    }

    @Test
    @Transactional
    void getAllCustomersByCurrentInstallmentPlansIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where currentInstallmentPlans is less than or equal to
        defaultCustomerFiltering(
            "currentInstallmentPlans.lessThanOrEqual=" + DEFAULT_CURRENT_INSTALLMENT_PLANS,
            "currentInstallmentPlans.lessThanOrEqual=" + SMALLER_CURRENT_INSTALLMENT_PLANS
        );
    }

    @Test
    @Transactional
    void getAllCustomersByCurrentInstallmentPlansIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where currentInstallmentPlans is less than
        defaultCustomerFiltering(
            "currentInstallmentPlans.lessThan=" + UPDATED_CURRENT_INSTALLMENT_PLANS,
            "currentInstallmentPlans.lessThan=" + DEFAULT_CURRENT_INSTALLMENT_PLANS
        );
    }

    @Test
    @Transactional
    void getAllCustomersByCurrentInstallmentPlansIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where currentInstallmentPlans is greater than
        defaultCustomerFiltering(
            "currentInstallmentPlans.greaterThan=" + SMALLER_CURRENT_INSTALLMENT_PLANS,
            "currentInstallmentPlans.greaterThan=" + DEFAULT_CURRENT_INSTALLMENT_PLANS
        );
    }

    @Test
    @Transactional
    void getAllCustomersByRiskScoreIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where riskScore equals to
        defaultCustomerFiltering("riskScore.equals=" + DEFAULT_RISK_SCORE, "riskScore.equals=" + UPDATED_RISK_SCORE);
    }

    @Test
    @Transactional
    void getAllCustomersByRiskScoreIsInShouldWork() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where riskScore in
        defaultCustomerFiltering("riskScore.in=" + DEFAULT_RISK_SCORE + "," + UPDATED_RISK_SCORE, "riskScore.in=" + UPDATED_RISK_SCORE);
    }

    @Test
    @Transactional
    void getAllCustomersByRiskScoreIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        // Get all the customerList where riskScore is not null
        defaultCustomerFiltering("riskScore.specified=true", "riskScore.specified=false");
    }

    private void defaultCustomerFiltering(String shouldBeFound, String shouldNotBeFound) throws Exception {
        defaultCustomerShouldBeFound(shouldBeFound);
        defaultCustomerShouldNotBeFound(shouldNotBeFound);
    }

    /**
     * Executes the search, and checks that the default entity is returned.
     */
    private void defaultCustomerShouldBeFound(String filter) throws Exception {
        restCustomerMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(customer.getId().intValue())))
            .andExpect(jsonPath("$.[*].externalId").value(hasItem(DEFAULT_EXTERNAL_ID)))
            .andExpect(jsonPath("$.[*].email").value(hasItem(DEFAULT_EMAIL)))
            .andExpect(jsonPath("$.[*].name").value(hasItem(DEFAULT_NAME)))
            .andExpect(jsonPath("$.[*].accountCreated").value(hasItem(DEFAULT_ACCOUNT_CREATED.toString())))
            .andExpect(jsonPath("$.[*].lifetimeTransactions").value(hasItem(DEFAULT_LIFETIME_TRANSACTIONS)))
            .andExpect(jsonPath("$.[*].lifetimeSpend").value(hasItem(sameNumber(DEFAULT_LIFETIME_SPEND))))
            .andExpect(jsonPath("$.[*].successfulPayments").value(hasItem(DEFAULT_SUCCESSFUL_PAYMENTS)))
            .andExpect(jsonPath("$.[*].failedPayments").value(hasItem(DEFAULT_FAILED_PAYMENTS)))
            .andExpect(jsonPath("$.[*].disputesFiled").value(hasItem(DEFAULT_DISPUTES_FILED)))
            .andExpect(jsonPath("$.[*].disputesWon").value(hasItem(DEFAULT_DISPUTES_WON)))
            .andExpect(jsonPath("$.[*].currentInstallmentPlans").value(hasItem(DEFAULT_CURRENT_INSTALLMENT_PLANS)))
            .andExpect(jsonPath("$.[*].riskScore").value(hasItem(DEFAULT_RISK_SCORE.toString())))
            .andExpect(jsonPath("$.[*].notes").value(hasItem(DEFAULT_NOTES)));

        // Check, that the count call also returns 1
        restCustomerMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("1"));
    }

    /**
     * Executes the search, and checks that the default entity is not returned.
     */
    private void defaultCustomerShouldNotBeFound(String filter) throws Exception {
        restCustomerMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());

        // Check, that the count call also returns 0
        restCustomerMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("0"));
    }

    @Test
    @Transactional
    void getNonExistingCustomer() throws Exception {
        // Get the customer
        restCustomerMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingCustomer() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the customer
        Customer updatedCustomer = customerRepository.findById(customer.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedCustomer are not directly saved in db
        em.detach(updatedCustomer);
        updatedCustomer
            .externalId(UPDATED_EXTERNAL_ID)
            .email(UPDATED_EMAIL)
            .name(UPDATED_NAME)
            .accountCreated(UPDATED_ACCOUNT_CREATED)
            .lifetimeTransactions(UPDATED_LIFETIME_TRANSACTIONS)
            .lifetimeSpend(UPDATED_LIFETIME_SPEND)
            .successfulPayments(UPDATED_SUCCESSFUL_PAYMENTS)
            .failedPayments(UPDATED_FAILED_PAYMENTS)
            .disputesFiled(UPDATED_DISPUTES_FILED)
            .disputesWon(UPDATED_DISPUTES_WON)
            .currentInstallmentPlans(UPDATED_CURRENT_INSTALLMENT_PLANS)
            .riskScore(UPDATED_RISK_SCORE)
            .notes(UPDATED_NOTES);
        CustomerDTO customerDTO = customerMapper.toDto(updatedCustomer);

        restCustomerMockMvc
            .perform(
                put(ENTITY_API_URL_ID, customerDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(customerDTO))
            )
            .andExpect(status().isOk());

        // Validate the Customer in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedCustomerToMatchAllProperties(updatedCustomer);
    }

    @Test
    @Transactional
    void putNonExistingCustomer() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        customer.setId(longCount.incrementAndGet());

        // Create the Customer
        CustomerDTO customerDTO = customerMapper.toDto(customer);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restCustomerMockMvc
            .perform(
                put(ENTITY_API_URL_ID, customerDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(customerDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Customer in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchCustomer() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        customer.setId(longCount.incrementAndGet());

        // Create the Customer
        CustomerDTO customerDTO = customerMapper.toDto(customer);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restCustomerMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(customerDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Customer in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamCustomer() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        customer.setId(longCount.incrementAndGet());

        // Create the Customer
        CustomerDTO customerDTO = customerMapper.toDto(customer);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restCustomerMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(customerDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Customer in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateCustomerWithPatch() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the customer using partial update
        Customer partialUpdatedCustomer = new Customer();
        partialUpdatedCustomer.setId(customer.getId());

        partialUpdatedCustomer
            .email(UPDATED_EMAIL)
            .lifetimeTransactions(UPDATED_LIFETIME_TRANSACTIONS)
            .lifetimeSpend(UPDATED_LIFETIME_SPEND)
            .currentInstallmentPlans(UPDATED_CURRENT_INSTALLMENT_PLANS)
            .riskScore(UPDATED_RISK_SCORE)
            .notes(UPDATED_NOTES);

        restCustomerMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedCustomer.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedCustomer))
            )
            .andExpect(status().isOk());

        // Validate the Customer in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertCustomerUpdatableFieldsEquals(createUpdateProxyForBean(partialUpdatedCustomer, customer), getPersistedCustomer(customer));
    }

    @Test
    @Transactional
    void fullUpdateCustomerWithPatch() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the customer using partial update
        Customer partialUpdatedCustomer = new Customer();
        partialUpdatedCustomer.setId(customer.getId());

        partialUpdatedCustomer
            .externalId(UPDATED_EXTERNAL_ID)
            .email(UPDATED_EMAIL)
            .name(UPDATED_NAME)
            .accountCreated(UPDATED_ACCOUNT_CREATED)
            .lifetimeTransactions(UPDATED_LIFETIME_TRANSACTIONS)
            .lifetimeSpend(UPDATED_LIFETIME_SPEND)
            .successfulPayments(UPDATED_SUCCESSFUL_PAYMENTS)
            .failedPayments(UPDATED_FAILED_PAYMENTS)
            .disputesFiled(UPDATED_DISPUTES_FILED)
            .disputesWon(UPDATED_DISPUTES_WON)
            .currentInstallmentPlans(UPDATED_CURRENT_INSTALLMENT_PLANS)
            .riskScore(UPDATED_RISK_SCORE)
            .notes(UPDATED_NOTES);

        restCustomerMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedCustomer.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedCustomer))
            )
            .andExpect(status().isOk());

        // Validate the Customer in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertCustomerUpdatableFieldsEquals(partialUpdatedCustomer, getPersistedCustomer(partialUpdatedCustomer));
    }

    @Test
    @Transactional
    void patchNonExistingCustomer() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        customer.setId(longCount.incrementAndGet());

        // Create the Customer
        CustomerDTO customerDTO = customerMapper.toDto(customer);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restCustomerMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, customerDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(customerDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Customer in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchCustomer() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        customer.setId(longCount.incrementAndGet());

        // Create the Customer
        CustomerDTO customerDTO = customerMapper.toDto(customer);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restCustomerMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(customerDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Customer in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamCustomer() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        customer.setId(longCount.incrementAndGet());

        // Create the Customer
        CustomerDTO customerDTO = customerMapper.toDto(customer);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restCustomerMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(customerDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Customer in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteCustomer() throws Exception {
        // Initialize the database
        insertedCustomer = customerRepository.saveAndFlush(customer);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the customer
        restCustomerMockMvc
            .perform(delete(ENTITY_API_URL_ID, customer.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return customerRepository.count();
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

    protected Customer getPersistedCustomer(Customer customer) {
        return customerRepository.findById(customer.getId()).orElseThrow();
    }

    protected void assertPersistedCustomerToMatchAllProperties(Customer expectedCustomer) {
        assertCustomerAllPropertiesEquals(expectedCustomer, getPersistedCustomer(expectedCustomer));
    }

    protected void assertPersistedCustomerToMatchUpdatableProperties(Customer expectedCustomer) {
        assertCustomerAllUpdatablePropertiesEquals(expectedCustomer, getPersistedCustomer(expectedCustomer));
    }
}
