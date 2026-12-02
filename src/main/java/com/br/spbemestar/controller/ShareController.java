package com.br.spbemestar.controller;

import com.br.spbemestar.dto.IssueDetailResponse;
import com.br.spbemestar.exception.ResourceNotFoundException;
import com.br.spbemestar.service.IssueQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.HtmlUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

@RestController
@RequiredArgsConstructor
public class ShareController {

    static final String SITE_NAME = "SP Bem-Estar";

    private final IssueQueryService issueQueryService;

    @GetMapping("/chamado/{id}")
    public ResponseEntity<String> issue(@PathVariable String id) {
        IssueDetailResponse issue;
        try {
            issue = issueQueryService.detail(Long.parseLong(id));
        } catch (NumberFormatException | ResourceNotFoundException e) {
            return ResponseEntity.status(HttpStatus.FOUND).header(HttpHeaders.LOCATION, "/").build();
        }
        String origin = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        return ResponseEntity.ok()
                .contentType(new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8))
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic())
                .body(page(issue, origin));
    }

    static String title(IssueDetailResponse issue) {
        return issue.neighborhood() == null ? issue.categoryName()
                : issue.categoryName() + " em " + issue.neighborhood();
    }

    static String description(IssueDetailResponse issue) {
        if (issue.community() != null && issue.community().resolved()) {
            return "Consertado, segundo quem passou por lá. Veja no mapa do " + SITE_NAME + ".";
        }
        int people = issue.reporterCount();
        String seen = people == 1 ? "1 pessoa viu este problema" : people + " pessoas viram este problema";
        return seen + ". Abra no mapa e diga se ainda está lá.";
    }

    private static String page(IssueDetailResponse issue, String origin) {
        String appUrl = origin + "/?issue=" + issue.id();
        String shareUrl = origin + "/chamado/" + issue.id();
        String photo = issue.reports().isEmpty() ? null : origin + issue.reports().getFirst().photoUrl();
        String title = title(issue);
        StringBuilder html = new StringBuilder()
                .append("<!doctype html>\n<html lang=\"pt-BR\">\n<head>\n")
                .append("<meta charset=\"utf-8\">\n")
                .append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n")
                .append("<title>").append(escape(title)).append(" | ").append(SITE_NAME).append("</title>\n")
                .append(meta("name", "description", description(issue)))
                .append(meta("property", "og:type", "website"))
                .append(meta("property", "og:site_name", SITE_NAME))
                .append(meta("property", "og:locale", "pt_BR"))
                .append(meta("property", "og:title", title))
                .append(meta("property", "og:description", description(issue)))
                .append(meta("property", "og:url", shareUrl));
        if (photo != null) {
            html.append(meta("property", "og:image", photo))
                    .append(meta("property", "og:image:alt", "Foto do problema: " + issue.categoryName()))
                    .append(meta("name", "twitter:card", "summary_large_image"));
        } else {
            html.append(meta("name", "twitter:card", "summary"));
        }
        return html
                .append("<link rel=\"canonical\" href=\"").append(escape(shareUrl)).append("\">\n")
                .append("<meta http-equiv=\"refresh\" content=\"0; url=").append(escape(appUrl)).append("\">\n")
                .append("</head>\n<body>\n")
                .append("<p><a href=\"").append(escape(appUrl)).append("\">Abrir o chamado no ")
                .append(SITE_NAME).append("</a></p>\n")
                .append("</body>\n</html>\n")
                .toString();
    }

    private static String meta(String attribute, String name, String content) {
        return "<meta " + attribute + "=\"" + name + "\" content=\"" + escape(content) + "\">\n";
    }

    private static String escape(String value) {
        return HtmlUtils.htmlEscape(value, "UTF-8");
    }
}
