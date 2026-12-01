package com.br.spbemestar.exception;

import org.springframework.http.HttpStatus;

public class GeocodingUnavailableException extends ApiException {

    public GeocodingUnavailableException(Throwable cause) {
        super(HttpStatus.SERVICE_UNAVAILABLE, "Busca indisponível",
                "A busca de endereços não respondeu. Tente de novo em instantes ou mova o mapa até o local.", cause);
    }
}
