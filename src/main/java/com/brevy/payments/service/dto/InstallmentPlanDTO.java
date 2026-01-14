package com.brevy.payments.service.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * A DTO for the {@link com.brevy.payments.domain.InstallmentPlan} entity.
 */
@SuppressWarnings("common-java:DuplicatedBlocks")
public class InstallmentPlanDTO implements Serializable {

    private Long id;

    private Integer totalInstallments;

    private BigDecimal amountPerInstallment;

    private Integer installmentsPaid;

    private LocalDate nextDueDate;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getTotalInstallments() {
        return totalInstallments;
    }

    public void setTotalInstallments(Integer totalInstallments) {
        this.totalInstallments = totalInstallments;
    }

    public BigDecimal getAmountPerInstallment() {
        return amountPerInstallment;
    }

    public void setAmountPerInstallment(BigDecimal amountPerInstallment) {
        this.amountPerInstallment = amountPerInstallment;
    }

    public Integer getInstallmentsPaid() {
        return installmentsPaid;
    }

    public void setInstallmentsPaid(Integer installmentsPaid) {
        this.installmentsPaid = installmentsPaid;
    }

    public LocalDate getNextDueDate() {
        return nextDueDate;
    }

    public void setNextDueDate(LocalDate nextDueDate) {
        this.nextDueDate = nextDueDate;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof InstallmentPlanDTO)) {
            return false;
        }

        InstallmentPlanDTO installmentPlanDTO = (InstallmentPlanDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, installmentPlanDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "InstallmentPlanDTO{" +
            "id=" + getId() +
            ", totalInstallments=" + getTotalInstallments() +
            ", amountPerInstallment=" + getAmountPerInstallment() +
            ", installmentsPaid=" + getInstallmentsPaid() +
            ", nextDueDate='" + getNextDueDate() + "'" +
            "}";
    }
}
