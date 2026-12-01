package com.br.spbemestar.dto;

import java.time.Instant;

public record MyReportItem(
        Long reportId,
        Long issueId,
        String category,
        String categoryName,
        String issueStatus,
        Instant sentAt,
        double latitude,
        double longitude,
        PhotoCheck photoCheck
) {

    public record PhotoCheck(String status, String predictedCategory, String classifiedBy) {
    }
}
