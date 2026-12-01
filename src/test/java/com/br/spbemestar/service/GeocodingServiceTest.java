package com.br.spbemestar.service;

import com.br.spbemestar.config.GeocodingProperties;
import com.br.spbemestar.dto.GeocodeResponse;
import com.br.spbemestar.exception.GeocodingUnavailableException;
import com.br.spbemestar.exception.InvalidGeocodeQueryException;
import com.br.spbemestar.service.cache.JsonCache;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GeocodingServiceTest {

    private static final GeocodingProperties PROPERTIES = new GeocodingProperties("https://geocoder.teste",
            "SP-Bem-Estar teste", "-46.83,-23.36,-46.36,-24.01", Duration.ofSeconds(5), Duration.ofDays(7),
            Duration.ZERO);

    private MockRestServiceServer server;
    private GeocodingService geocoding;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(PROPERTIES.url())
                .defaultHeader(HttpHeaders.USER_AGENT, PROPERTIES.userAgent());
        server = MockRestServiceServer.bindTo(builder).build();
        SimpleMeterRegistry meters = new SimpleMeterRegistry();
        JsonCache noCache = new JsonCache(null, JsonMapper.builder().build(), meters, null, false);
        geocoding = new GeocodingService(builder.build(), PROPERTIES, noCache, meters);
    }

    @Test
    void searchesInsideSaoPauloAndShortensTheNames() {
        server.expect(requestTo(org.hamcrest.Matchers.startsWith("https://geocoder.teste/search")))
                .andExpect(queryParam("q", "Avenida%20Paulista%201000"))
                .andExpect(queryParam("bounded", "1"))
                .andExpect(queryParam("countrycodes", "br"))
                .andExpect(header(HttpHeaders.USER_AGENT, "SP-Bem-Estar teste"))
                .andRespond(withSuccess("""
                        [{"lat": "-23.5648865", "lon": "-46.6519180",
                          "display_name": "1000, Avenida Paulista, Morro dos Ingleses, Bela Vista, São Paulo, Região Sudeste, 01310-100, Brasil"},
                         {"lat": "-23.55", "lon": "-46.63", "display_name": "Praça da Sé, Sé, São Paulo, Brasil"},
                         {"lat": "-23.5501", "lon": "-46.6301", "display_name": "Praça da Sé, Sé, São Paulo, Brasil"}]
                        """, MediaType.APPLICATION_JSON));

        GeocodeResponse response = geocoding.search("  Avenida   Paulista 1000 ");

        assertThat(response.places()).hasSize(2);
        GeocodeResponse.Place first = response.places().getFirst();
        assertThat(first.name()).isEqualTo("Avenida Paulista, 1000");
        assertThat(first.detail()).isEqualTo("Morro dos Ingleses, Bela Vista, São Paulo");
        assertThat(first.latitude()).isEqualTo(-23.5648865);
        assertThat(response.places().get(1).name()).isEqualTo("Praça da Sé");
        server.verify();
    }

    @Test
    void refusesQueriesTooShortOrTooLongWithoutCallingTheService() {
        assertThatThrownBy(() -> geocoding.search("ab")).isInstanceOf(InvalidGeocodeQueryException.class);
        assertThatThrownBy(() -> geocoding.search("x".repeat(121))).isInstanceOf(InvalidGeocodeQueryException.class);
        assertThatThrownBy(() -> geocoding.search(null)).isInstanceOf(InvalidGeocodeQueryException.class);
        server.verify();
    }

    @Test
    void anUnavailableServiceBecomesA503() {
        server.expect(requestTo(org.hamcrest.Matchers.startsWith("https://geocoder.teste/search")))
                .andRespond(withServerError());

        assertThatThrownBy(() -> geocoding.search("Rua Augusta"))
                .isInstanceOf(GeocodingUnavailableException.class);
    }
}
