package com.br.spbemestar.service;

import com.br.spbemestar.config.GeocodingProperties;
import com.br.spbemestar.dto.GeocodeResponse;
import com.br.spbemestar.exception.GeocodingUnavailableException;
import com.br.spbemestar.exception.InvalidGeocodeQueryException;
import com.br.spbemestar.service.cache.JsonCache;
import io.micrometer.core.instrument.MeterRegistry;
import tools.jackson.databind.JsonNode;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class GeocodingService {

    static final int MIN_LENGTH = 3;
    static final int MAX_LENGTH = 120;
    private static final int RESULTS = 8;

    private final RestClient client;
    private final GeocodingProperties properties;
    private final JsonCache cache;
    private final MeterRegistry meters;
    private long lastCallNanos;

    public GeocodingService(RestClient client, GeocodingProperties properties, JsonCache cache, MeterRegistry meters) {
        this.client = client;
        this.properties = properties;
        this.cache = cache;
        this.meters = meters;
    }

    public GeocodeResponse search(String rawQuery) {
        String query = rawQuery == null ? "" : rawQuery.strip().replaceAll("\\s+", " ");
        if (query.length() < MIN_LENGTH || query.length() > MAX_LENGTH) {
            throw new InvalidGeocodeQueryException();
        }
        return cache.get("geocode", query.toLowerCase(Locale.ROOT), properties.cacheTtl(), GeocodeResponse.class,
                () -> fetch(query));
    }

    private GeocodeResponse fetch(String query) {
        waitTurn();
        JsonNode results;
        try {
            results = client.get()
                    .uri(uri -> uri.path("/search")
                            .queryParam("format", "jsonv2")
                            .queryParam("q", query)
                            .queryParam("countrycodes", "br")
                            .queryParam("viewbox", properties.viewbox())
                            .queryParam("bounded", 1)
                            .queryParam("limit", RESULTS)
                            .queryParam("accept-language", "pt-BR")
                            .build())
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientException e) {
            meters.counter("spbemestar.geocoding.requests", "result", "error").increment();
            throw new GeocodingUnavailableException(e);
        }
        Map<String, GeocodeResponse.Place> unique = new LinkedHashMap<>();
        if (results != null) {
            for (JsonNode result : results) {
                GeocodeResponse.Place place = place(result);
                unique.putIfAbsent(place.name() + "|" + place.detail(), place);
            }
        }
        List<GeocodeResponse.Place> places = new ArrayList<>(unique.values());
        meters.counter("spbemestar.geocoding.requests", "result", places.isEmpty() ? "empty" : "found").increment();
        return new GeocodeResponse(places);
    }

    private static GeocodeResponse.Place place(JsonNode result) {
        List<String> parts = Arrays.stream(result.path("display_name").asString().split(","))
                .map(String::strip).filter(part -> !part.isEmpty()).toList();
        String name = parts.isEmpty() ? "" : parts.getFirst();
        if (parts.size() > 1 && name.chars().allMatch(Character::isDigit)) {
            name = parts.get(1) + ", " + name;
            parts = parts.subList(1, parts.size());
        }
        String detail = String.join(", ", parts.subList(Math.min(1, parts.size()), Math.min(4, parts.size())));
        return new GeocodeResponse.Place(name, detail, result.path("lat").asDouble(), result.path("lon").asDouble());
    }

    private synchronized void waitTurn() {
        long interval = properties.minInterval().toNanos();
        long wait = lastCallNanos + interval - System.nanoTime();
        if (wait > 0) {
            try {
                Thread.sleep(wait / 1_000_000, (int) (wait % 1_000_000));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        lastCallNanos = System.nanoTime();
    }
}
