package com.brevy.payments.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * A InstallmentPlan.
 */
@Entity
@Table(name = "installment_plan")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@SuppressWarnings("common-java:DuplicatedBlocks")
public class InstallmentPlan implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @Column(name = "total_installments")
    private Integer totalInstallments;

    @Column(name = "amount_per_installment", precision = 21, scale = 2)
    private BigDecimal amountPerInstallment;

    @Column(name = "installments_paid")
    private Integer installmentsPaid;

    @Column(name = "next_due_date")
    private LocalDate nextDueDate;

    @JsonIgnoreProperties(value = { "installmentPlan", "shipping", "subscription", "customer", "issues" }, allowSetters = true)
    @OneToOne(fetch = FetchType.LAZY, mappedBy = "installmentPlan")
    private Transaction transaction;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Long getId() {
        return this.id;
    }

    public InstallmentPlan id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getTotalInstallments() {
        return this.totalInstallments;
    }

    public InstallmentPlan totalInstallments(Integer totalInstallments) {
        this.setTotalInstallments(totalInstallments);
        return this;
    }

    public void setTotalInstallments(Integer totalInstallments) {
        this.totalInstallments = totalInstallments;
    }

    public BigDecimal getAmountPerInstallment() {
        return this.amountPerInstallment;
    }

    public InstallmentPlan amountPerInstallment(BigDecimal amountPerInstallment) {
        this.setAmountPerInstallment(amountPerInstallment);
        return this;
    }

    public void setAmountPerInstallment(BigDecimal amountPerInstallment) {
        this.amountPerInstallment = amountPerInstallment;
    }

    public Integer getInstallmentsPaid() {
        return this.installmentsPaid;
    }

    public InstallmentPlan installmentsPaid(Integer installmentsPaid) {
        this.setInstallmentsPaid(installmentsPaid);
        return this;
    }

    public void setInstallmentsPaid(Integer installmentsPaid) {
        this.installmentsPaid = installmentsPaid;
    }

    public LocalDate getNextDueDate() {
        return this.nextDueDate;
    }

    public InstallmentPlan nextDueDate(LocalDate nextDueDate) {
        this.setNextDueDate(nextDueDate);
        return this;
    }

    public void setNextDueDate(LocalDate nextDueDate) {
        this.nextDueDate = nextDueDate;
    }

    public Transaction getTransaction() {
        return this.transaction;
    }

    public void setTransaction(Transaction transaction) {
        if (this.transaction != null) {
            this.transaction.setInstallmentPlan(null);
        }
        if (transaction != null) {
            transaction.setInstallmentPlan(this);
        }
        this.transaction = transaction;
    }

    public InstallmentPlan transaction(Transaction transaction) {
        this.setTransaction(transaction);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof InstallmentPlan)) {
            return false;
        }
        return getId() != null && getId().equals(((InstallmentPlan) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "InstallmentPlan{" +
            "id=" + getId() +
            ", totalInstallments=" + getTotalInstallments() +
            ", amountPerInstallment=" + getAmountPerInstallment() +
            ", installmentsPaid=" + getInstallmentsPaid() +
            ", nextDueDate='" + getNextDueDate() + "'" +
            "}";
    }
}
