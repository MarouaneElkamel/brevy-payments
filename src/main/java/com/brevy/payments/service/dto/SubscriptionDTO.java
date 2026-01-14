package com.brevy.payments.service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * A DTO for the {@link com.brevy.payments.domain.Subscription} entity.
 */
@Schema(description = "Refactored Subscription Entity.")
@SuppressWarnings("common-java:DuplicatedBlocks")
public class SubscriptionDTO implements Serializable {

    private Long id;

    private String externalId;

    private Integer monthsActive;

    private BigDecimal monthlyAmount;

    private LocalDate nextBoxShipsDate;

    private String status;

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

    public Integer getMonthsActive() {
        return monthsActive;
    }

    public void setMonthsActive(Integer monthsActive) {
        this.monthsActive = monthsActive;
    }

    public BigDecimal getMonthlyAmount() {
        return monthlyAmount;
    }

    public void setMonthlyAmount(BigDecimal monthlyAmount) {
        this.monthlyAmount = monthlyAmount;
    }

    public LocalDate getNextBoxShipsDate() {
        return nextBoxShipsDate;
    }

    public void setNextBoxShipsDate(LocalDate nextBoxShipsDate) {
        this.nextBoxShipsDate = nextBoxShipsDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SubscriptionDTO)) {
            return false;
        }

        SubscriptionDTO subscriptionDTO = (SubscriptionDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, subscriptionDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "SubscriptionDTO{" +
            "id=" + getId() +
            ", externalId='" + getExternalId() + "'" +
            ", monthsActive=" + getMonthsActive() +
            ", monthlyAmount=" + getMonthlyAmount() +
            ", nextBoxShipsDate='" + getNextBoxShipsDate() + "'" +
            ", status='" + getStatus() + "'" +
            "}";
    }
}
