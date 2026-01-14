package com.brevy.payments.domain.enumeration;

/**
 * The IssueStatus enumeration.
 */
public enum IssueStatus {
    PENDING,
    PROCESSING,
    AUTO_RESOLVED,
    HUMAN_REVIEW_REQUIRED,
    ESCALATED,
    RESOLVED,
}
