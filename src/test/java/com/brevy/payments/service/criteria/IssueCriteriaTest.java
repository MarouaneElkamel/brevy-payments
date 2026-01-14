package com.brevy.payments.service.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.assertj.core.api.Condition;
import org.junit.jupiter.api.Test;

class IssueCriteriaTest {

    @Test
    void newIssueCriteriaHasAllFiltersNullTest() {
        var issueCriteria = new IssueCriteria();
        assertThat(issueCriteria).is(criteriaFiltersAre(Objects::isNull));
    }

    @Test
    void issueCriteriaFluentMethodsCreatesFiltersTest() {
        var issueCriteria = new IssueCriteria();

        setAllFilters(issueCriteria);

        assertThat(issueCriteria).is(criteriaFiltersAre(Objects::nonNull));
    }

    @Test
    void issueCriteriaCopyCreatesNullFilterTest() {
        var issueCriteria = new IssueCriteria();
        var copy = issueCriteria.copy();

        assertThat(issueCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(
                    copyFiltersAre(copy, (a, b) -> (a == null || a instanceof Boolean) ? a == b : (a != b && a.equals(b)))
                ),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::isNull)),
            criteria -> assertThat(criteria).isEqualTo(issueCriteria)
        );
    }

    @Test
    void issueCriteriaCopyDuplicatesEveryExistingFilterTest() {
        var issueCriteria = new IssueCriteria();
        setAllFilters(issueCriteria);

        var copy = issueCriteria.copy();

        assertThat(issueCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(
                    copyFiltersAre(copy, (a, b) -> (a == null || a instanceof Boolean) ? a == b : (a != b && a.equals(b)))
                ),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::nonNull)),
            criteria -> assertThat(criteria).isEqualTo(issueCriteria)
        );
    }

    @Test
    void toStringVerifier() {
        var issueCriteria = new IssueCriteria();

        assertThat(issueCriteria).hasToString("IssueCriteria{}");
    }

    private static void setAllFilters(IssueCriteria issueCriteria) {
        issueCriteria.id();
        issueCriteria.externalId();
        issueCriteria.type();
        issueCriteria.status();
        issueCriteria.priority();
        issueCriteria.amount();
        issueCriteria.merchant();
        issueCriteria.errorCode();
        issueCriteria.autoRetryCount();
        issueCriteria.isRecurring();
        issueCriteria.installmentNumber();
        issueCriteria.installmentsTotal();
        issueCriteria.amountDue();
        issueCriteria.daysOverdue();
        issueCriteria.reason();
        issueCriteria.daysSincePurchase();
        issueCriteria.isInstallmentPlan();
        issueCriteria.installmentsPaid();
        issueCriteria.aiRecommendation();
        issueCriteria.aiConfidence();
        issueCriteria.createdAt();
        issueCriteria.updatedAt();
        issueCriteria.decisionId();
        issueCriteria.statusHistoryId();
        issueCriteria.customerId();
        issueCriteria.transactionId();
        issueCriteria.distinct();
    }

    private static Condition<IssueCriteria> criteriaFiltersAre(Function<Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId()) &&
                condition.apply(criteria.getExternalId()) &&
                condition.apply(criteria.getType()) &&
                condition.apply(criteria.getStatus()) &&
                condition.apply(criteria.getPriority()) &&
                condition.apply(criteria.getAmount()) &&
                condition.apply(criteria.getMerchant()) &&
                condition.apply(criteria.getErrorCode()) &&
                condition.apply(criteria.getAutoRetryCount()) &&
                condition.apply(criteria.getIsRecurring()) &&
                condition.apply(criteria.getInstallmentNumber()) &&
                condition.apply(criteria.getInstallmentsTotal()) &&
                condition.apply(criteria.getAmountDue()) &&
                condition.apply(criteria.getDaysOverdue()) &&
                condition.apply(criteria.getReason()) &&
                condition.apply(criteria.getDaysSincePurchase()) &&
                condition.apply(criteria.getIsInstallmentPlan()) &&
                condition.apply(criteria.getInstallmentsPaid()) &&
                condition.apply(criteria.getAiRecommendation()) &&
                condition.apply(criteria.getAiConfidence()) &&
                condition.apply(criteria.getCreatedAt()) &&
                condition.apply(criteria.getUpdatedAt()) &&
                condition.apply(criteria.getDecisionId()) &&
                condition.apply(criteria.getStatusHistoryId()) &&
                condition.apply(criteria.getCustomerId()) &&
                condition.apply(criteria.getTransactionId()) &&
                condition.apply(criteria.getDistinct()),
            "every filter matches"
        );
    }

    private static Condition<IssueCriteria> copyFiltersAre(IssueCriteria copy, BiFunction<Object, Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId(), copy.getId()) &&
                condition.apply(criteria.getExternalId(), copy.getExternalId()) &&
                condition.apply(criteria.getType(), copy.getType()) &&
                condition.apply(criteria.getStatus(), copy.getStatus()) &&
                condition.apply(criteria.getPriority(), copy.getPriority()) &&
                condition.apply(criteria.getAmount(), copy.getAmount()) &&
                condition.apply(criteria.getMerchant(), copy.getMerchant()) &&
                condition.apply(criteria.getErrorCode(), copy.getErrorCode()) &&
                condition.apply(criteria.getAutoRetryCount(), copy.getAutoRetryCount()) &&
                condition.apply(criteria.getIsRecurring(), copy.getIsRecurring()) &&
                condition.apply(criteria.getInstallmentNumber(), copy.getInstallmentNumber()) &&
                condition.apply(criteria.getInstallmentsTotal(), copy.getInstallmentsTotal()) &&
                condition.apply(criteria.getAmountDue(), copy.getAmountDue()) &&
                condition.apply(criteria.getDaysOverdue(), copy.getDaysOverdue()) &&
                condition.apply(criteria.getReason(), copy.getReason()) &&
                condition.apply(criteria.getDaysSincePurchase(), copy.getDaysSincePurchase()) &&
                condition.apply(criteria.getIsInstallmentPlan(), copy.getIsInstallmentPlan()) &&
                condition.apply(criteria.getInstallmentsPaid(), copy.getInstallmentsPaid()) &&
                condition.apply(criteria.getAiRecommendation(), copy.getAiRecommendation()) &&
                condition.apply(criteria.getAiConfidence(), copy.getAiConfidence()) &&
                condition.apply(criteria.getCreatedAt(), copy.getCreatedAt()) &&
                condition.apply(criteria.getUpdatedAt(), copy.getUpdatedAt()) &&
                condition.apply(criteria.getDecisionId(), copy.getDecisionId()) &&
                condition.apply(criteria.getStatusHistoryId(), copy.getStatusHistoryId()) &&
                condition.apply(criteria.getCustomerId(), copy.getCustomerId()) &&
                condition.apply(criteria.getTransactionId(), copy.getTransactionId()) &&
                condition.apply(criteria.getDistinct(), copy.getDistinct()),
            "every filter matches"
        );
    }
}
