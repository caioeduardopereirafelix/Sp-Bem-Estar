package com.br.spbemestar.controller;

import com.br.spbemestar.config.OpenApiConfig;
import com.br.spbemestar.config.ReporterId;
import com.br.spbemestar.dto.CreateReportRequest;
import com.br.spbemestar.dto.ReportResponse;
import com.br.spbemestar.exception.InvalidPhotoException;
import com.br.spbemestar.service.CitizenAccountService;
import com.br.spbemestar.service.ReportService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;
    private final CitizenAccountService citizens;

    @SecurityRequirement(name = OpenApiConfig.REPORTER)
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ReportResponse create(@RequestPart("photo") MultipartFile photo,
                                 @RequestPart(value = "extraPhoto", required = false) List<MultipartFile> extraPhotos,
                                 @Valid @ModelAttribute CreateReportRequest request,
                                 @ReporterId UUID reporterId) throws IOException {
        citizens.requireAccount(reporterId);
        if (photo.isEmpty()) {
            throw new InvalidPhotoException("A foto é obrigatória");
        }
        List<MultipartFile> extras = extraPhotos == null ? List.of() : extraPhotos;
        if (extras.size() > ReportService.MAX_EXTRA_PHOTOS) {
            throw new InvalidPhotoException("Envie no máximo " + (ReportService.MAX_EXTRA_PHOTOS + 1)
                    + " fotos por relato");
        }
        List<byte[]> extraBytes = new ArrayList<>();
        for (MultipartFile extra : extras) {
            if (extra.isEmpty()) {
                throw new InvalidPhotoException("Uma das fotos extras está vazia");
            }
            extraBytes.add(extra.getBytes());
        }
        return ReportResponse.from(reportService.create(reporterId,
                request.category(), request.latitude(), request.longitude(), photo.getBytes(), extraBytes));
    }
}
