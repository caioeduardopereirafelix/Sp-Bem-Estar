package com.br.spbemestar.controller;

import com.br.spbemestar.dto.GeocodeResponse;
import com.br.spbemestar.service.GeocodingService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/geocode")
@RequiredArgsConstructor
public class GeocodeController {

    private final GeocodingService geocoding;

    @GetMapping
    public GeocodeResponse search(@RequestParam(required = false) String q) {
        return geocoding.search(q);
    }
}
