package com.brevy.payments.domain.enumeration;

/**
 * The TakenAction enumeration.
 */
public enum TakenAction {
    RETRY_PAYMENT,
    MODIFY_PLAN,
    REFUND,
    CANCEL_PLAN,
    REJECT_DISPUTE,
    NO_ACTION,
}
