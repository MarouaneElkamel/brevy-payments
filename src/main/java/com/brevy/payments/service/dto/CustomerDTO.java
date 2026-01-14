package com.brevy.payments.service.dto;

import com.brevy.payments.domain.enumeration.RiskScore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Lob;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * A DTO for the {@link com.brevy.payments.domain.Customer} entity.
 */
@Schema(description = "Customer entity.")
@SuppressWarnings("common-java:DuplicatedBlocks")
public class CustomerDTO implements Serializable {

    private Long id;

    @NotNull
    private String externalId;

    @NotNull
    private String email;

    private String name;

    private LocalDate accountCreated;

    private Integer lifetimeTransactions;

    private BigDecimal lifetimeSpend;

    private Integer successfulPayments;

    private Integer failedPayments;

    private Integer disputesFiled;

    private Integer disputesWon;

    private Integer currentInstallmentPlans;

    private RiskScore riskScore;

    @Lob
    private String notes;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getExternalId() {
        return externalId;
    }

    public void setExternalId(String externalId) {
        this.externalId = externalId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public LocalDate getAccountCreated() {
        return accountCreated;
    }

    public void setAccountCreated(LocalDate accountCreated) {
        this.accountCreated = accountCreated;
    }

    public Integer getLifetimeTransactions() {
        return lifetimeTransactions;
    }

    public void setLifetimeTransactions(Integer lifetimeTransactions) {
        this.lifetimeTransactions = lifetimeTransactions;
    }

    public BigDecimal getLifetimeSpend() {
        return lifetimeSpend;
    }

    public void setLifetimeSpend(BigDecimal lifetimeSpend) {
        this.lifetimeSpend = lifetimeSpend;
    }

    public Integer getSuccessfulPayments() {
        return successfulPayments;
    }

    public void setSuccessfulPayments(Integer successfulPayments) {
        this.successfulPayments = successfulPayments;
    }

    public Integer getFailedPayments() {
        return failedPayments;
    }

    public void setFailedPayments(Integer failedPayments) {
        this.failedPayments = failedPayments;
    }

    public Integer getDisputesFiled() {
        return disputesFiled;
    }

    public void setDisputesFiled(Integer disputesFiled) {
        this.disputesFiled = disputesFiled;
    }

    public Integer getDisputesWon() {
        return disputesWon;
    }

    public void setDisputesWon(Integer disputesWon) {
        this.disputesWon = disputesWon;
    }

    public Integer getCurrentInstallmentPlans() {
        return currentInstallmentPlans;
    }

    public void setCurrentInstallmentPlans(Integer currentInstallmentPlans) {
        this.currentInstallmentPlans = currentInstallmentPlans;
    }

    public RiskScore getRiskScore() {
        return riskScore;
    }

    public void setRiskScore(RiskScore riskScore) {
        this.riskScore = riskScore;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CustomerDTO)) {
            return false;
        }

        CustomerDTO customerDTO = (CustomerDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, customerDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "CustomerDTO{" +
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
