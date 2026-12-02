package com.br.spbemestar.controller;

import com.br.spbemestar.TestPhotos;
import com.br.spbemestar.TestReporters;
import com.br.spbemestar.TestcontainersConfiguration;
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

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ShareControllerTests {

    @Autowired MockMvcTester mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired ReportService reportService;

    @Test
    void theSharedLinkShowsAPreviewWithThePhotoAndOpensTheIssueInTheApp() {
        Long issueId = reportService.create(TestReporters.ID, "POTHOLE", -27.31, -49.31, TestPhotos.jpeg()).issueId();
        String photoId = jdbc.queryForObject("SELECT photo_id FROM report WHERE issue_id = ?", String.class, issueId);

        assertThat(mvc.get().uri("/chamado/" + issueId).exchange())
                .hasStatusOk()
                .hasContentTypeCompatibleWith(MediaType.TEXT_HTML)
                .bodyText()
                .contains("<meta property=\"og:title\" content=\"Buraco")
                .contains("1 pessoa viu este problema")
                .contains("<meta property=\"og:image\" content=\"http://localhost/api/v1/photos/" + photoId + "\">")
                .contains("<meta property=\"og:url\" content=\"http://localhost/chamado/" + issueId + "\">")
                .contains("<meta name=\"twitter:card\" content=\"summary_large_image\">")
                .contains("<meta http-equiv=\"refresh\" content=\"0; url=http://localhost/?issue=" + issueId + "\">");
    }

    @Test
    void anUnknownIssueGoesToTheHomePage() {
        for (String id : new String[]{"999999999", "abc"}) {
            assertThat(mvc.get().uri("/chamado/" + id).exchange())
                    .hasStatus(HttpStatus.FOUND)
                    .hasHeader(HttpHeaders.LOCATION, "/");
        }
    }
}
