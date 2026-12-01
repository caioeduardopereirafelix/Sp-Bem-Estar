package com.br.spbemestar.repository;

import com.br.spbemestar.model.Issue;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface IssueRepository extends JpaRepository<Issue, Long> {

    String PEOPLE_FROM_REPORTS = """
            WITH people AS (
                SELECT r.issue_id, coalesce(r.reporter_hash, 'relato-' || r.id) AS person
                FROM report r
                WHERE r.moderation_status IS DISTINCT FROM 'REJECTED'
            """;
    String PEOPLE_FROM_CONFIRMATIONS = """
                UNION
                SELECT c.issue_id, c.reporter_hash
                FROM issue_confirmation c
                WHERE c.still_there
            """;
    String UPDATE_PRIORITY = """
            ),
            reporters AS (
                SELECT issue_id, count(DISTINCT person) AS total FROM people GROUP BY issue_id
            )
            UPDATE issue i
            SET reporter_count = rp.total,
                priority_score = round((c.severity_weight * ln(1 + rp.total)
                    * (1 + GREATEST(EXTRACT(EPOCH FROM (CAST(:now AS timestamptz) - i.first_reported_at)), 0) / 2592000)
                )::numeric, 4)
            FROM category c, reporters rp
            WHERE c.code = i.category_code
              AND rp.issue_id = i.id
              AND i.status NOT IN ('RESOLVED', 'DISCARDED')
            """;

    @Query(value = """
            SELECT i.* FROM issue i
            WHERE i.category_code = :category
              AND i.status NOT IN ('RESOLVED', 'DISCARDED')
              AND i.last_reported_at > :since
              AND ST_DWithin(i.location, ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography, :radius)
            ORDER BY i.location <-> ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography
            LIMIT 1
            """, nativeQuery = true)
    Optional<Issue> findNearestOpen(@Param("category") String category,
                                    @Param("latitude") double latitude,
                                    @Param("longitude") double longitude,
                                    @Param("radius") double radiusMeters,
                                    @Param("since") Instant since);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Issue i WHERE i.id = :id")
    Optional<Issue> findForUpdate(@Param("id") Long id);

    @Modifying(flushAutomatically = true)
    @Query(value = PEOPLE_FROM_REPORTS + " AND r.issue_id = :id " + PEOPLE_FROM_CONFIRMATIONS + " AND c.issue_id = :id "
            + UPDATE_PRIORITY + " AND i.id = :id", nativeQuery = true)
    int recalculatePriority(@Param("id") Long id, @Param("now") Instant now);

    @Modifying
    @Query(value = PEOPLE_FROM_REPORTS + PEOPLE_FROM_CONFIRMATIONS + UPDATE_PRIORITY, nativeQuery = true)
    int recalculateOpenPriorities(@Param("now") Instant now);
}
