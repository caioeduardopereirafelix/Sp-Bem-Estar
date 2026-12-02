package com.br.spbemestar.service;

import com.br.spbemestar.dto.BoundingBox;
import com.br.spbemestar.dto.GeoJsonFeatureCollection;
import com.br.spbemestar.dto.IssueDetailResponse;
import com.br.spbemestar.exception.ResourceNotFoundException;
import com.br.spbemestar.model.Issue;
import com.br.spbemestar.model.IssueStatus;
import com.br.spbemestar.repository.IssueQueryRepository;
import com.br.spbemestar.repository.IssueRepository;
import com.br.spbemestar.repository.ReportRepository;
import com.br.spbemestar.util.PhotoUrls;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class IssueQueryService {

    private final IssueQueryRepository issueQueries;
    private final IssueRepository issues;
    private final ReportRepository reports;
    private final CommunityConfirmationService confirmations;

    public GeoJsonFeatureCollection search(BoundingBox bbox, String category, IssueStatus status, int limit) {
        return GeoJsonFeatureCollection.of(issueQueries.search(bbox, category, status, limit));
    }

    @Transactional(readOnly = true)
    public IssueDetailResponse detail(Long id) {
        Issue issue = issues.findById(id)
                .filter(i -> i.getStatus() != IssueStatus.DISCARDED)
                .orElseThrow(() -> new ResourceNotFoundException("Chamado", id));
        List<IssueDetailResponse.ReportItem> reportItems = reports.findVisibleByIssue(id).stream()
                .map(r -> new IssueDetailResponse.ReportItem(r.getId(), r.getCreatedAt(),
                        PhotoUrls.path(r.getPhotoId()), r.photoIds().stream().map(PhotoUrls::path).toList(),
                        r.getClassificationStatus().name()))
                .toList();

        return new IssueDetailResponse(
                issue.getId(),
                issue.getCategory().getCode(),
                issue.getCategory().getName(),
                issue.getStatus().name(),
                issue.latitude(),
                issue.longitude(),
                issue.neighborhoodName(),
                issue.getReportCount(),
                issue.getReporterCount(),
                reports.countReporters(id),
                issue.getPriorityScore(),
                issue.getFirstReportedAt(),
                issue.getLastReportedAt(),
                reportItems,
                confirmations.summary(issue));
    }
}
