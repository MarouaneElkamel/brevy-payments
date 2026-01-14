package com.brevy.payments.domain;

import static com.brevy.payments.domain.ShippingTestSamples.*;
import static com.brevy.payments.domain.TransactionTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.brevy.payments.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class ShippingTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Shipping.class);
        Shipping shipping1 = getShippingSample1();
        Shipping shipping2 = new Shipping();
        assertThat(shipping1).isNotEqualTo(shipping2);

        shipping2.setId(shipping1.getId());
        assertThat(shipping1).isEqualTo(shipping2);

        shipping2 = getShippingSample2();
        assertThat(shipping1).isNotEqualTo(shipping2);
    }

    @Test
    void transactionTest() {
        Shipping shipping = getShippingRandomSampleGenerator();
        Transaction transactionBack = getTransactionRandomSampleGenerator();

        shipping.setTransaction(transactionBack);
        assertThat(shipping.getTransaction()).isEqualTo(transactionBack);
        assertThat(transactionBack.getShipping()).isEqualTo(shipping);

        shipping.transaction(null);
        assertThat(shipping.getTransaction()).isNull();
        assertThat(transactionBack.getShipping()).isNull();
    }
}
