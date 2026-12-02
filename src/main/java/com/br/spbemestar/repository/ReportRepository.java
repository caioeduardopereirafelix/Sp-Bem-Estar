package com.br.spbemestar.repository;

import com.br.spbemestar.model.Report;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReportRepository extends JpaRepository<Report, Long> {

    List<Report> findByIssueIdOrderByCreatedAt(Long issueId);

    @Query(value = """
            SELECT count(DISTINCT coalesce(reporter_hash, 'relato-' || id)) FROM report
            WHERE issue_id = :issueId AND moderation_status IS DISTINCT FROM 'REJECTED'
            """, nativeQuery = true)
    int countReporters(@Param("issueId") Long issueId);

    @Query("""
            SELECT r FROM Report r
            WHERE r.issue.id = :issueId
              AND (r.moderationStatus IS NULL OR r.moderationStatus <> com.br.spbemestar.model.ModerationDecision.REJECTED)
            ORDER BY r.createdAt
            """)
    List<Report> findVisibleByIssue(@Param("issueId") Long issueId);

    @Query(value = """
            SELECT r FROM Report r JOIN FETCH r.issue JOIN FETCH r.category
            WHERE r.reporterHash = :reporterHash
            ORDER BY r.createdAt DESC, r.id DESC
            """, countQuery = "SELECT count(r) FROM Report r WHERE r.reporterHash = :reporterHash")
    Page<Report> findByReporter(@Param("reporterHash") String reporterHash, Pageable pageable);

    interface ImpactRow {
        int getReported();

        int getFixed();

        int getPeople();
    }

    @Query(value = """
            WITH mine AS (
                SELECT DISTINCT r.issue_id, i.status FROM report r JOIN issue i ON i.id = r.issue_id
                WHERE r.reporter_hash = :reporterHash
                  AND r.moderation_status IS DISTINCT FROM 'REJECTED'
                  AND i.status <> 'DISCARDED'
            ), others AS (
                SELECT coalesce(r.reporter_hash, 'relato-' || r.id) AS person FROM report r
                WHERE r.issue_id IN (SELECT issue_id FROM mine)
                  AND r.moderation_status IS DISTINCT FROM 'REJECTED'
                UNION
                SELECT c.reporter_hash FROM issue_confirmation c
                WHERE c.issue_id IN (SELECT issue_id FROM mine) AND c.still_there
            )
            SELECT (SELECT count(*) FROM mine) AS reported,
                   (SELECT count(*) FROM mine WHERE status = 'RESOLVED') AS fixed,
                   (SELECT count(*) FROM others WHERE person <> :reporterHash) AS people
            """, nativeQuery = true)
    ImpactRow impactOf(@Param("reporterHash") String reporterHash);
}
