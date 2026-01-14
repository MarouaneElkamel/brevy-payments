package com.brevy.payments.service.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.assertj.core.api.Condition;
import org.junit.jupiter.api.Test;

class CustomerCriteriaTest {

    @Test
    void newCustomerCriteriaHasAllFiltersNullTest() {
        var customerCriteria = new CustomerCriteria();
        assertThat(customerCriteria).is(criteriaFiltersAre(Objects::isNull));
    }

    @Test
    void customerCriteriaFluentMethodsCreatesFiltersTest() {
        var customerCriteria = new CustomerCriteria();

        setAllFilters(customerCriteria);

        assertThat(customerCriteria).is(criteriaFiltersAre(Objects::nonNull));
    }

    @Test
    void customerCriteriaCopyCreatesNullFilterTest() {
        var customerCriteria = new CustomerCriteria();
        var copy = customerCriteria.copy();

        assertThat(customerCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(
                    copyFiltersAre(copy, (a, b) -> (a == null || a instanceof Boolean) ? a == b : (a != b && a.equals(b)))
                ),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::isNull)),
            criteria -> assertThat(criteria).isEqualTo(customerCriteria)
        );
    }

    @Test
    void customerCriteriaCopyDuplicatesEveryExistingFilterTest() {
        var customerCriteria = new CustomerCriteria();
        setAllFilters(customerCriteria);

        var copy = customerCriteria.copy();

        assertThat(customerCriteria).satisfies(
            criteria ->
                assertThat(criteria).is(
                    copyFiltersAre(copy, (a, b) -> (a == null || a instanceof Boolean) ? a == b : (a != b && a.equals(b)))
                ),
            criteria -> assertThat(criteria).isEqualTo(copy),
            criteria -> assertThat(criteria).hasSameHashCodeAs(copy)
        );

        assertThat(copy).satisfies(
            criteria -> assertThat(criteria).is(criteriaFiltersAre(Objects::nonNull)),
            criteria -> assertThat(criteria).isEqualTo(customerCriteria)
        );
    }

    @Test
    void toStringVerifier() {
        var customerCriteria = new CustomerCriteria();

        assertThat(customerCriteria).hasToString("CustomerCriteria{}");
    }

    private static void setAllFilters(CustomerCriteria customerCriteria) {
        customerCriteria.id();
        customerCriteria.externalId();
        customerCriteria.email();
        customerCriteria.name();
        customerCriteria.accountCreated();
        customerCriteria.lifetimeTransactions();
        customerCriteria.lifetimeSpend();
        customerCriteria.successfulPayments();
        customerCriteria.failedPayments();
        customerCriteria.disputesFiled();
        customerCriteria.disputesWon();
        customerCriteria.currentInstallmentPlans();
        customerCriteria.riskScore();
        customerCriteria.transactionsId();
        customerCriteria.issuesId();
        customerCriteria.distinct();
    }

    private static Condition<CustomerCriteria> criteriaFiltersAre(Function<Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId()) &&
                condition.apply(criteria.getExternalId()) &&
                condition.apply(criteria.getEmail()) &&
                condition.apply(criteria.getName()) &&
                condition.apply(criteria.getAccountCreated()) &&
                condition.apply(criteria.getLifetimeTransactions()) &&
                condition.apply(criteria.getLifetimeSpend()) &&
                condition.apply(criteria.getSuccessfulPayments()) &&
                condition.apply(criteria.getFailedPayments()) &&
                condition.apply(criteria.getDisputesFiled()) &&
                condition.apply(criteria.getDisputesWon()) &&
                condition.apply(criteria.getCurrentInstallmentPlans()) &&
                condition.apply(criteria.getRiskScore()) &&
                condition.apply(criteria.getTransactionsId()) &&
                condition.apply(criteria.getIssuesId()) &&
                condition.apply(criteria.getDistinct()),
            "every filter matches"
        );
    }

    private static Condition<CustomerCriteria> copyFiltersAre(CustomerCriteria copy, BiFunction<Object, Object, Boolean> condition) {
        return new Condition<>(
            criteria ->
                condition.apply(criteria.getId(), copy.getId()) &&
                condition.apply(criteria.getExternalId(), copy.getExternalId()) &&
                condition.apply(criteria.getEmail(), copy.getEmail()) &&
                condition.apply(criteria.getName(), copy.getName()) &&
                condition.apply(criteria.getAccountCreated(), copy.getAccountCreated()) &&
                condition.apply(criteria.getLifetimeTransactions(), copy.getLifetimeTransactions()) &&
                condition.apply(criteria.getLifetimeSpend(), copy.getLifetimeSpend()) &&
                condition.apply(criteria.getSuccessfulPayments(), copy.getSuccessfulPayments()) &&
                condition.apply(criteria.getFailedPayments(), copy.getFailedPayments()) &&
                condition.apply(criteria.getDisputesFiled(), copy.getDisputesFiled()) &&
                condition.apply(criteria.getDisputesWon(), copy.getDisputesWon()) &&
                condition.apply(criteria.getCurrentInstallmentPlans(), copy.getCurrentInstallmentPlans()) &&
                condition.apply(criteria.getRiskScore(), copy.getRiskScore()) &&
                condition.apply(criteria.getTransactionsId(), copy.getTransactionsId()) &&
                condition.apply(criteria.getIssuesId(), copy.getIssuesId()) &&
                condition.apply(criteria.getDistinct(), copy.getDistinct()),
            "every filter matches"
        );
    }
}
