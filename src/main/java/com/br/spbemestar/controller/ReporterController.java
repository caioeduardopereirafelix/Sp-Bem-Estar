package com.br.spbemestar.controller;

import com.br.spbemestar.config.OpenApiConfig;
import com.br.spbemestar.config.ReporterId;
import com.br.spbemestar.dto.MyImpact;
import com.br.spbemestar.dto.MyReportItem;
import com.br.spbemestar.dto.PageResponse;
import com.br.spbemestar.dto.RefreshTokenRequest;
import com.br.spbemestar.dto.ReporterTokenResponse;
import com.br.spbemestar.service.MyReportsService;
import com.br.spbemestar.service.ReporterTokenService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reporters")
@RequiredArgsConstructor
public class ReporterController {

    private final ReporterTokenService reporterTokens;
    private final MyReportsService myReports;

    @PostMapping("/refresh")
    public ReporterTokenResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return reporterTokens.refresh(request.refreshToken());
    }

    @SecurityRequirement(name = OpenApiConfig.REPORTER)
    @GetMapping("/me/reports")
    public PageResponse<MyReportItem> myReports(@ReporterId UUID reporterId,
                                                @RequestParam(defaultValue = "0") @Min(0) int page,
                                                @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return myReports.list(reporterId, page, size);
    }

    @SecurityRequirement(name = OpenApiConfig.REPORTER)
    @GetMapping("/me/impact")
    public MyImpact myImpact(@ReporterId UUID reporterId) {
        return myReports.impact(reporterId);
    }
}
