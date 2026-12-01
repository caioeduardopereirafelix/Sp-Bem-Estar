package com.br.spbemestar.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "issue_confirmation")
public class IssueConfirmation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "issue_id", nullable = false)
    private Long issueId;

    @Column(name = "reporter_hash", nullable = false)
    private String reporterHash;

    @Column(name = "still_there", nullable = false)
    private boolean stillThere;

    @Column(name = "confirmed_at", nullable = false)
    private Instant confirmedAt;

    private IssueConfirmation(Long issueId, String reporterHash, boolean stillThere, Instant confirmedAt) {
        this.issueId = Objects.requireNonNull(issueId);
        this.reporterHash = Objects.requireNonNull(reporterHash);
        this.stillThere = stillThere;
        this.confirmedAt = Objects.requireNonNull(confirmedAt);
    }

    public static IssueConfirmation of(Long issueId, String reporterHash, boolean stillThere, Instant confirmedAt) {
        return new IssueConfirmation(issueId, reporterHash, stillThere, confirmedAt);
    }

    public void change(boolean stillThere, Instant confirmedAt) {
        this.stillThere = stillThere;
        this.confirmedAt = Objects.requireNonNull(confirmedAt);
    }
}
