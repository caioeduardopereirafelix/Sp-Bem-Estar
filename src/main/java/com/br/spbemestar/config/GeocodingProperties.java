package com.br.spbemestar.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties("app.geocoding")
public record GeocodingProperties(
        @DefaultValue("https://nominatim.openstreetmap.org") String url,
        @DefaultValue("SP-Bem-Estar (https://github.com/caioeduardopereirafelix/Sp-Bem-Estar)") String userAgent,
        @DefaultValue("-46.83,-23.36,-46.36,-24.01") String viewbox,
        @DefaultValue("5s") Duration timeout,
        @DefaultValue("7d") Duration cacheTtl,
        @DefaultValue("1s") Duration minInterval
) {
}
