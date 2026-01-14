package com.brevy.payments.service.dto;

import com.brevy.payments.domain.enumeration.IssueStatus;
import com.brevy.payments.domain.enumeration.IssueStatus;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

/**
 * A DTO for the {@link com.brevy.payments.domain.StatusHistory} entity.
 */
@SuppressWarnings("common-java:DuplicatedBlocks")
public class StatusHistoryDTO implements Serializable {

    private Long id;

    private IssueStatus previousStatus;

    private IssueStatus newStatus;

    private Instant changedAt;

    private String transitionNote;

    private IssueDTO issue;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public IssueStatus getPreviousStatus() {
        return previousStatus;
    }

    public void setPreviousStatus(IssueStatus previousStatus) {
        this.previousStatus = previousStatus;
    }

    public IssueStatus getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(IssueStatus newStatus) {
        this.newStatus = newStatus;
    }

    public Instant getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(Instant changedAt) {
        this.changedAt = changedAt;
    }

    public String getTransitionNote() {
        return transitionNote;
    }

    public void setTransitionNote(String transitionNote) {
        this.transitionNote = transitionNote;
    }

    public IssueDTO getIssue() {
        return issue;
    }

    public void setIssue(IssueDTO issue) {
        this.issue = issue;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof StatusHistoryDTO)) {
            return false;
        }

        StatusHistoryDTO statusHistoryDTO = (StatusHistoryDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, statusHistoryDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "StatusHistoryDTO{" +
            "id=" + getId() +
            ", previousStatus='" + getPreviousStatus() + "'" +
            ", newStatus='" + getNewStatus() + "'" +
            ", changedAt='" + getChangedAt() + "'" +
            ", transitionNote='" + getTransitionNote() + "'" +
            ", issue=" + getIssue() +
            "}";
    }
}
