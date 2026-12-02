package com.br.spbemestar.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record IssueDetailResponse(
        Long id,
        String category,
        String categoryName,
        String status,
        double latitude,
        double longitude,
        String neighborhood,
        int reportCount,
        int reporterCount,
        int photoReporterCount,
        BigDecimal priorityScore,
        Instant firstReportedAt,
        Instant lastReportedAt,
        List<ReportItem> reports,
        ConfirmationSummary community
) {

    public record ReportItem(Long id, Instant createdAt, String photoUrl, List<String> photoUrls,
                             String classificationStatus) {
    }
}
