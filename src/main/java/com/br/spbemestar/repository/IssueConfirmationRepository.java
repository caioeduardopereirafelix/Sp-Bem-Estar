package com.br.spbemestar.repository;

import com.br.spbemestar.model.IssueConfirmation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface IssueConfirmationRepository extends JpaRepository<IssueConfirmation, Long> {

    Optional<IssueConfirmation> findByIssueIdAndReporterHash(Long issueId, String reporterHash);

    long countByIssueIdAndStillThere(Long issueId, boolean stillThere);

    @Query("""
            SELECT max(c.confirmedAt) FROM IssueConfirmation c
            WHERE c.issueId = :issueId AND c.stillThere = true
            """)
    Optional<Instant> lastStillThere(@Param("issueId") Long issueId);
}
