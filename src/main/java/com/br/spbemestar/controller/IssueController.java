package com.br.spbemestar.controller;

import com.br.spbemestar.config.OpenApiConfig;
import com.br.spbemestar.config.ReporterId;
import com.br.spbemestar.dto.BoundingBox;
import com.br.spbemestar.dto.ConfirmationRequest;
import com.br.spbemestar.dto.ConfirmationSummary;
import com.br.spbemestar.dto.GeoJsonFeatureCollection;
import com.br.spbemestar.dto.IssueDetailResponse;
import com.br.spbemestar.model.IssueStatus;
import com.br.spbemestar.service.CitizenAccountService;
import com.br.spbemestar.service.CommunityConfirmationService;
import com.br.spbemestar.service.IssueQueryService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/issues")
@RequiredArgsConstructor
public class IssueController {

    private final IssueQueryService issueQueryService;
    private final CommunityConfirmationService confirmations;
    private final CitizenAccountService citizens;

    @GetMapping
    public GeoJsonFeatureCollection search(@RequestParam(required = false) String bbox,
                                           @RequestParam(required = false) String category,
                                           @RequestParam(required = false) IssueStatus status,
                                           @RequestParam(defaultValue = "500") @Min(1) @Max(1000) int limit) {
        BoundingBox box = bbox == null ? null : BoundingBox.parse(bbox);
        return issueQueryService.search(box, category, status, limit);
    }

    @GetMapping("/{id}")
    public IssueDetailResponse detail(@PathVariable Long id) {
        return issueQueryService.detail(id);
    }

    @SecurityRequirement(name = OpenApiConfig.REPORTER)
    @PostMapping("/{id}/confirmations")
    public ConfirmationSummary confirm(@PathVariable Long id, @Valid @RequestBody ConfirmationRequest request,
                                       @ReporterId UUID reporterId) {
        citizens.requireAccount(reporterId);
        return confirmations.confirm(reporterId, id, request.stillThere());
    }
}
