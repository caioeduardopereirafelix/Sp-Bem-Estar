package com.br.spbemestar.controller;

import com.br.spbemestar.TestPhotos;
import com.br.spbemestar.TestcontainersConfiguration;
import com.br.spbemestar.config.ReporterJwt;
import com.br.spbemestar.service.ClassificationService;
import com.br.spbemestar.service.CommunityConfirmationService;
import com.br.spbemestar.service.ReportService;
import com.br.spbemestar.service.ReporterTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class MyReportsTests {

    @Autowired MockMvcTester mvc;
    @Autowired ReporterTokenService reporterTokens;
    @Autowired ReporterJwt reporterJwt;
    @Autowired ReportService reportService;
    @Autowired ClassificationService classification;
    @Autowired CommunityConfirmationService confirmations;

    @Test
    void listsOwnReportsNewestFirst() {
        String token = reporterTokens.issueFor(UUID.randomUUID()).accessToken();
        UUID me = subject(token);
        Long first = reportService.create(me, "POTHOLE", -25.10, -47.10, TestPhotos.jpeg()).issueId();
        Long second = reportService.create(me, "TRASH", -25.20, -47.20, TestPhotos.jpeg()).issueId();
        reportService.create(subject(reporterTokens.issueFor(UUID.randomUUID()).accessToken()), "POTHOLE", -25.30, -47.30, TestPhotos.jpeg());

        MvcTestResult result = myReports("Bearer " + token);

        assertThat(result).hasStatusOk().bodyJson().extractingPath("$.total").isEqualTo(2);
        assertThat(result).bodyJson().extractingPath("$.items[*].issueId").asArray().containsExactly(
                second.intValue(), first.intValue());
        assertThat(result).bodyJson().extractingPath("$.items[0].issueStatus").isEqualTo("OPEN");
        assertThat(result).bodyJson().extractingPath("$.items[0].categoryName").isEqualTo("Descarte irregular de lixo ou entulho");
        assertThat(result).bodyJson().extractingPath("$.items[1].issueStatus").isEqualTo("OPEN");
    }

    @Test
    void showsWhatTheClassifierSawInThePhoto() {
        String token = reporterTokens.issueFor(UUID.randomUUID()).accessToken();
        Long reportId = reportService.create(subject(token), "POTHOLE", -25.40, -47.40, TestPhotos.jpeg()).reportId();

        assertThat(myReports("Bearer " + token)).bodyJson().extractingPath("$.items[0].photoCheck.status")
                .isEqualTo("PENDING");

        classification.apply(reportId, "OTHER", 0.93);
        MvcTestResult checked = myReports("Bearer " + token);
        assertThat(checked).bodyJson().extractingPath("$.items[0].photoCheck.status").isEqualTo("MISMATCH");
        assertThat(checked).bodyJson().extractingPath("$.items[0].photoCheck.predictedCategory").isEqualTo("OTHER");
    }

    @Test
    void summarizesTheImpactOfTheReports() {
        String token = reporterTokens.issueFor(UUID.randomUUID()).accessToken();
        UUID me = subject(token);
        Long pothole = reportService.create(me, "POTHOLE", -25.60, -47.60, TestPhotos.jpeg()).issueId();
        reportService.create(me, "POTHOLE", -25.60, -47.60, TestPhotos.jpeg());
        Long trash = reportService.create(me, "TRASH", -25.70, -47.70, TestPhotos.jpeg()).issueId();
        reportService.create(UUID.randomUUID(), "POTHOLE", -25.60, -47.60, TestPhotos.jpeg());
        confirmations.confirm(UUID.randomUUID(), trash, true);
        confirmations.confirm(me, pothole, true);
        for (int i = 0; i < 3; i++) {
            confirmations.confirm(UUID.randomUUID(), trash, false);
        }

        MvcTestResult result = mvc.get().uri("/api/v1/reporters/me/impact")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token).exchange();

        assertThat(result).hasStatusOk().bodyJson().extractingPath("$.reported").isEqualTo(2);
        assertThat(result).bodyJson().extractingPath("$.fixed").isEqualTo(1);
        assertThat(result).bodyJson().extractingPath("$.people").isEqualTo(2);
        assertThat(mvc.get().uri("/api/v1/reporters/me/impact").exchange()).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void newIdentityStartsWithoutReports() {
        assertThat(myReports("Bearer " + reporterTokens.issueFor(UUID.randomUUID()).accessToken())).hasStatusOk()
                .bodyJson().extractingPath("$.total").isEqualTo(0);
    }

    @Test
    void requiresTheCitizenToken() {
        assertThat(myReports(null)).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(myReports("Bearer nao-e-um-jwt")).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    private MvcTestResult myReports(String authorization) {
        var request = mvc.get().uri("/api/v1/reporters/me/reports");
        if (authorization != null) {
            request.header(HttpHeaders.AUTHORIZATION, authorization);
        }
        return request.exchange();
    }

    private UUID subject(String token) {
        return UUID.fromString(reporterJwt.decoder().decode(token).getSubject());
    }
}
