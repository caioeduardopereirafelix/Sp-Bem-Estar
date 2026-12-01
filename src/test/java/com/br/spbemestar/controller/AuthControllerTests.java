package com.br.spbemestar.controller;

import com.br.spbemestar.TestPhotos;
import com.br.spbemestar.TestReporters;
import com.br.spbemestar.TestcontainersConfiguration;
import com.br.spbemestar.service.ReportService;
import com.br.spbemestar.service.CitizenAccountService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthControllerTests {

    @Autowired MockMvcTester mvc;
    @Autowired ReportService reportService;
    @Autowired CitizenAccountService citizens;

    @Test
    void rejectsMalformedLogin() {
        assertThat(mvc.post().uri("/api/v1/auth/code").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"nao-e-email\"}").exchange()).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(mvc.post().uri("/api/v1/auth/verify").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"a@b.com\", \"code\": \"12ab\"}").exchange()).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void citizenRoutesStayPublic() {
        Long id = newIssue(-25.02);

        assertThat(mvc.get().uri("/api/v1/issues/{id}", id).exchange()).hasStatusOk();
        assertThat(mvc.get().uri("/api/v1/categories").exchange()).hasStatusOk();
        assertThat(mvc.get().uri("/").exchange()).hasStatusOk();
        assertThat(mvc.get().uri("/privacidade.html").exchange()).hasStatusOk();
        assertThat(mvc.get().uri("/termos.html").exchange()).hasStatusOk();
        assertThat(mvc.get().uri("/manifest.webmanifest").exchange()).hasStatusOk()
                .hasContentType("application/manifest+json");
        assertThat(mvc.get().uri("/icons/icon-192.png").exchange()).hasStatusOk();
        assertThat(mvc.get().uri("/offline.html").exchange()).hasStatusOk();
        assertThat(mvc.get().uri("/fonts/atkinson-400.woff2").exchange()).hasStatusOk();
        assertThat(mvc.get().uri("/vendor/leaflet-maplibre-gl.js").exchange()).hasStatusOk();
        assertThat(mvc.get().uri("/api/v1/privacy").exchange()).hasStatusOk()
                .bodyJson().extractingPath("$.contact").isNull();
        assertThat(mvc.get().uri("/actuator/health").exchange()).hasStatusOk();
        assertThat(mvc.get().uri("/v3/api-docs").exchange()).hasStatusOk()
                .bodyJson().extractingPath("$.components.securitySchemes.reporter.scheme").isEqualTo("bearer");
        assertThat(mvc.post().uri("/api/v1/reports").multipart()
                .header(HttpHeaders.AUTHORIZATION, TestReporters.bearer(citizens))
                .file("photo", TestPhotos.jpeg())
                .param("category", "TRASH").param("latitude", "-25.03").param("longitude", "-47.00")
                .exchange()).hasStatus(HttpStatus.CREATED);
    }

    @Test
    void routesNotDeclaredPublicRequireLogin() {
        assertThat(mvc.delete().uri("/api/v1/issues/1").exchange()).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(mvc.patch().uri("/api/v1/issues/1/status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"RESOLVED\"}").exchange()).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    private Long newIssue(double lat) {
        return reportService.create(TestReporters.ID, "POTHOLE", lat, -47.00, TestPhotos.jpeg()).issueId();
    }
}
