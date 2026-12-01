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
}
