package com.brevy.payments.domain;

import com.brevy.payments.domain.enumeration.RiskScore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * Customer entity.
 */
@Entity
@Table(name = "customer")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@SuppressWarnings("common-java:DuplicatedBlocks")
public class Customer implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @NotNull
    @Column(name = "external_id", nullable = false, unique = true)
    private String externalId;

    @NotNull
    @Column(name = "email", nullable = false)
    private String email;

    @Column(name = "name")
    private String name;

    @Column(name = "account_created")
    private LocalDate accountCreated;

    @Column(name = "lifetime_transactions")
    private Integer lifetimeTransactions;

    @Column(name = "lifetime_spend", precision = 21, scale = 2)
    private BigDecimal lifetimeSpend;

    @Column(name = "successful_payments")
    private Integer successfulPayments;

    @Column(name = "failed_payments")
    private Integer failedPayments;

    @Column(name = "disputes_filed")
    private Integer disputesFiled;

    @Column(name = "disputes_won")
    private Integer disputesWon;

    @Column(name = "current_installment_plans")
    private Integer currentInstallmentPlans;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_score")
    private RiskScore riskScore;

    @Column(name = "notes")
    private String notes;

    @OneToMany(fetch = FetchType.LAZY, mappedBy = "customer")
    @Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
    @JsonIgnoreProperties(value = { "installmentPlan", "shipping", "subscription", "customer", "issues" }, allowSetters = true)
    private Set<Transaction> transactions = new HashSet<>();

    @OneToMany(fetch = FetchType.LAZY, mappedBy = "customer")
    @Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
    @JsonIgnoreProperties(value = { "decision", "statusHistories", "customer", "transaction" }, allowSetters = true)
    private Set<Issue> issues = new HashSet<>();

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Long getId() {
        return this.id;
    }

    public Customer id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getExternalId() {
        return this.externalId;
    }

    public Customer externalId(String externalId) {
        this.setExternalId(externalId);
        return this;
    }

    public void setExternalId(String externalId) {
        this.externalId = externalId;
    }

    public String getEmail() {
        return this.email;
    }

    public Customer email(String email) {
        this.setEmail(email);
        return this;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getName() {
        return this.name;
    }

    public Customer name(String name) {
        this.setName(name);
        return this;
    }

    public void setName(String name) {
        this.name = name;
    }

    public LocalDate getAccountCreated() {
        return this.accountCreated;
    }

    public Customer accountCreated(LocalDate accountCreated) {
        this.setAccountCreated(accountCreated);
        return this;
    }

    public void setAccountCreated(LocalDate accountCreated) {
        this.accountCreated = accountCreated;
    }

    public Integer getLifetimeTransactions() {
        return this.lifetimeTransactions;
    }

    public Customer lifetimeTransactions(Integer lifetimeTransactions) {
        this.setLifetimeTransactions(lifetimeTransactions);
        return this;
    }

    public void setLifetimeTransactions(Integer lifetimeTransactions) {
        this.lifetimeTransactions = lifetimeTransactions;
    }

    public BigDecimal getLifetimeSpend() {
        return this.lifetimeSpend;
    }

    public Customer lifetimeSpend(BigDecimal lifetimeSpend) {
        this.setLifetimeSpend(lifetimeSpend);
        return this;
    }

    public void setLifetimeSpend(BigDecimal lifetimeSpend) {
        this.lifetimeSpend = lifetimeSpend;
    }

    public Integer getSuccessfulPayments() {
        return this.successfulPayments;
    }

    public Customer successfulPayments(Integer successfulPayments) {
        this.setSuccessfulPayments(successfulPayments);
        return this;
    }

    public void setSuccessfulPayments(Integer successfulPayments) {
        this.successfulPayments = successfulPayments;
    }

    public Integer getFailedPayments() {
        return this.failedPayments;
    }

    public Customer failedPayments(Integer failedPayments) {
        this.setFailedPayments(failedPayments);
        return this;
    }

    public void setFailedPayments(Integer failedPayments) {
        this.failedPayments = failedPayments;
    }

    public Integer getDisputesFiled() {
        return this.disputesFiled;
    }

    public Customer disputesFiled(Integer disputesFiled) {
        this.setDisputesFiled(disputesFiled);
        return this;
    }

    public void setDisputesFiled(Integer disputesFiled) {
        this.disputesFiled = disputesFiled;
    }

    public Integer getDisputesWon() {
        return this.disputesWon;
    }

    public Customer disputesWon(Integer disputesWon) {
        this.setDisputesWon(disputesWon);
        return this;
    }

    public void setDisputesWon(Integer disputesWon) {
        this.disputesWon = disputesWon;
    }

    public Integer getCurrentInstallmentPlans() {
        return this.currentInstallmentPlans;
    }

    public Customer currentInstallmentPlans(Integer currentInstallmentPlans) {
        this.setCurrentInstallmentPlans(currentInstallmentPlans);
        return this;
    }

    public void setCurrentInstallmentPlans(Integer currentInstallmentPlans) {
        this.currentInstallmentPlans = currentInstallmentPlans;
    }

    public RiskScore getRiskScore() {
        return this.riskScore;
    }

    public Customer riskScore(RiskScore riskScore) {
        this.setRiskScore(riskScore);
        return this;
    }

    public void setRiskScore(RiskScore riskScore) {
        this.riskScore = riskScore;
    }

    public String getNotes() {
        return this.notes;
    }

    public Customer notes(String notes) {
        this.setNotes(notes);
        return this;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Set<Transaction> getTransactions() {
        return this.transactions;
    }

    public void setTransactions(Set<Transaction> transactions) {
        if (this.transactions != null) {
            this.transactions.forEach(i -> i.setCustomer(null));
        }
        if (transactions != null) {
            transactions.forEach(i -> i.setCustomer(this));
        }
        this.transactions = transactions;
    }

    public Customer transactions(Set<Transaction> transactions) {
        this.setTransactions(transactions);
        return this;
    }

    public Customer addTransactions(Transaction transaction) {
        this.transactions.add(transaction);
        transaction.setCustomer(this);
        return this;
    }

    public Customer removeTransactions(Transaction transaction) {
        this.transactions.remove(transaction);
        transaction.setCustomer(null);
        return this;
    }

    public Set<Issue> getIssues() {
        return this.issues;
    }

    public void setIssues(Set<Issue> issues) {
        if (this.issues != null) {
            this.issues.forEach(i -> i.setCustomer(null));
        }
        if (issues != null) {
            issues.forEach(i -> i.setCustomer(this));
        }
        this.issues = issues;
    }

    public Customer issues(Set<Issue> issues) {
        this.setIssues(issues);
        return this;
    }

    public Customer addIssues(Issue issue) {
        this.issues.add(issue);
        issue.setCustomer(this);
        return this;
    }

    public Customer removeIssues(Issue issue) {
        this.issues.remove(issue);
        issue.setCustomer(null);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Customer)) {
            return false;
        }
        return getId() != null && getId().equals(((Customer) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "Customer{" +
            "id=" + getId() +
            ", externalId='" + getExternalId() + "'" +
            ", email='" + getEmail() + "'" +
            ", name='" + getName() + "'" +
            ", accountCreated='" + getAccountCreated() + "'" +
            ", lifetimeTransactions=" + getLifetimeTransactions() +
            ", lifetimeSpend=" + getLifetimeSpend() +
            ", successfulPayments=" + getSuccessfulPayments() +
            ", failedPayments=" + getFailedPayments() +
            ", disputesFiled=" + getDisputesFiled() +
            ", disputesWon=" + getDisputesWon() +
            ", currentInstallmentPlans=" + getCurrentInstallmentPlans() +
            ", riskScore='" + getRiskScore() + "'" +
            ", notes='" + getNotes() + "'" +
            "}";
    }
}
