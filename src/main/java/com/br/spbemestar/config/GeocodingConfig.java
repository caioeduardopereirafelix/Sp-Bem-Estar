package com.br.spbemestar.config;

import com.br.spbemestar.service.GeocodingService;
import com.br.spbemestar.service.cache.JsonCache;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(GeocodingProperties.class)
public class GeocodingConfig {

    @Bean
    GeocodingService geocodingService(GeocodingProperties properties, JsonCache cache, MeterRegistry meters,
                                      ObjectProvider<ObservationRegistry> observations) {
        RestClient.Builder client = RestClients.withTimeout(properties.timeout())
                .baseUrl(properties.url())
                .defaultHeader(HttpHeaders.USER_AGENT, properties.userAgent());
        observations.ifAvailable(client::observationRegistry);
        return new GeocodingService(client.build(), properties, cache, meters);
    }
}
