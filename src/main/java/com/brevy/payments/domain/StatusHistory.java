package com.brevy.payments.domain;

import com.brevy.payments.domain.enumeration.IssueStatus;
import com.brevy.payments.domain.enumeration.IssueStatus;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * A StatusHistory.
 */
@Entity
@Table(name = "status_history")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@SuppressWarnings("common-java:DuplicatedBlocks")
public class StatusHistory implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status")
    private IssueStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status")
    private IssueStatus newStatus;

    @Column(name = "changed_at")
    private Instant changedAt;

    @Column(name = "transition_note")
    private String transitionNote;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnoreProperties(value = { "decision", "statusHistories", "customer", "transaction" }, allowSetters = true)
    private Issue issue;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Long getId() {
        return this.id;
    }

    public StatusHistory id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public IssueStatus getPreviousStatus() {
        return this.previousStatus;
    }

    public StatusHistory previousStatus(IssueStatus previousStatus) {
        this.setPreviousStatus(previousStatus);
        return this;
    }

    public void setPreviousStatus(IssueStatus previousStatus) {
        this.previousStatus = previousStatus;
    }

    public IssueStatus getNewStatus() {
        return this.newStatus;
    }

    public StatusHistory newStatus(IssueStatus newStatus) {
        this.setNewStatus(newStatus);
        return this;
    }

    public void setNewStatus(IssueStatus newStatus) {
        this.newStatus = newStatus;
    }

    public Instant getChangedAt() {
        return this.changedAt;
    }

    public StatusHistory changedAt(Instant changedAt) {
        this.setChangedAt(changedAt);
        return this;
    }

    public void setChangedAt(Instant changedAt) {
        this.changedAt = changedAt;
    }

    public String getTransitionNote() {
        return this.transitionNote;
    }

    public StatusHistory transitionNote(String transitionNote) {
        this.setTransitionNote(transitionNote);
        return this;
    }

    public void setTransitionNote(String transitionNote) {
        this.transitionNote = transitionNote;
    }

    public Issue getIssue() {
        return this.issue;
    }

    public void setIssue(Issue issue) {
        this.issue = issue;
    }

    public StatusHistory issue(Issue issue) {
        this.setIssue(issue);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof StatusHistory)) {
            return false;
        }
        return getId() != null && getId().equals(((StatusHistory) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "StatusHistory{" +
            "id=" + getId() +
            ", previousStatus='" + getPreviousStatus() + "'" +
            ", newStatus='" + getNewStatus() + "'" +
            ", changedAt='" + getChangedAt() + "'" +
            ", transitionNote='" + getTransitionNote() + "'" +
            "}";
    }
}
