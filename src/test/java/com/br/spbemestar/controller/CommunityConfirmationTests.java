package com.br.spbemestar.controller;

import com.br.spbemestar.TestPhotos;
import com.br.spbemestar.TestReporters;
import com.br.spbemestar.TestcontainersConfiguration;
import com.br.spbemestar.service.CitizenAccountService;
import com.br.spbemestar.service.ReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CommunityConfirmationTests {

    @Autowired MockMvcTester mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired ReportService reportService;
    @Autowired CitizenAccountService citizens;

    @Test
    void threePeopleConfirmingTheFixCloseTheIssue() {
        Long id = newIssue(-24.10);

        assertThat(vote(id, false, person())).hasStatusOk().bodyJson().extractingPath("$.fixed").isEqualTo(1);
        assertThat(vote(id, false, person())).bodyJson().extractingPath("$.resolved").isEqualTo(false);
        MvcTestResult third = vote(id, false, person());

        assertThat(third).hasStatusOk().bodyJson().extractingPath("$.resolved").isEqualTo(true);
        assertThat(third).bodyJson().extractingPath("$.fixedNeeded").isEqualTo(3);
        assertThat(status(id)).isEqualTo("RESOLVED");
        assertThat(jdbc.queryForObject("SELECT resolved_at IS NOT NULL FROM issue WHERE id = ?", Boolean.class, id))
                .isTrue();
        assertThat(mvc.get().uri("/api/v1/issues/{id}", id).exchange()).hasStatusOk()
                .bodyJson().extractingPath("$.community.resolved").isEqualTo(true);
        assertThat(vote(id, true, person())).hasStatus(HttpStatus.CONFLICT)
                .bodyJson().extractingPath("$.title").isEqualTo("Chamado encerrado");

        Long again = reportService.create(TestReporters.ID, "POTHOLE", -24.10, -47.50, TestPhotos.jpeg()).issueId();
        assertThat(again).isNotEqualTo(id);
    }

    @Test
    void peopleSayingItIsStillThereKeepTheIssueOpen() {
        Long id = newIssue(-24.11);
        for (int i = 0; i < 3; i++) {
            vote(id, true, person());
        }
        for (int i = 0; i < 3; i++) {
            vote(id, false, person());
        }

        assertThat(status(id)).isEqualTo("OPEN");
        assertThat(mvc.get().uri("/api/v1/issues/{id}", id).exchange()).bodyJson()
                .extractingPath("$.community.lastStillThereAt").isNotNull();
    }

    @Test
    void eachPersonCountsOnceAndCanChangeTheVote() {
        Long id = newIssue(-24.12);
        String someone = person();

        vote(id, false, someone);
        vote(id, false, someone);
        MvcTestResult changed = vote(id, true, someone);

        assertThat(changed).bodyJson().extractingPath("$.fixed").isEqualTo(0);
        assertThat(changed).bodyJson().extractingPath("$.stillThere").isEqualTo(1);
    }

    @Test
    void votingRequiresLogin() {
        Long id = newIssue(-24.13);

        assertThat(vote(id, false, null)).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(vote(999_999_999L, false, person())).hasStatus(HttpStatus.NOT_FOUND);
    }

    private Long newIssue(double latitude) {
        return reportService.create(TestReporters.ID, "POTHOLE", latitude, -47.50, TestPhotos.jpeg()).issueId();
    }

    private String person() {
        return TestReporters.bearer(citizens);
    }

    private String status(Long id) {
        return jdbc.queryForObject("SELECT status FROM issue WHERE id = ?", String.class, id);
    }

    private MvcTestResult vote(Long id, boolean stillThere, String authorization) {
        var request = mvc.post().uri("/api/v1/issues/{id}/confirmations", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"stillThere\": " + stillThere + "}");
        if (authorization != null) {
            request = request.header(HttpHeaders.AUTHORIZATION, authorization);
        }
        return request.exchange();
    }
}
