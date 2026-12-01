package com.br.spbemestar.exception;

import org.springframework.http.HttpStatus;

public class InvalidGeocodeQueryException extends ApiException {

    public InvalidGeocodeQueryException() {
        super(HttpStatus.BAD_REQUEST, "Busca inválida", "Digite de 3 a 120 caracteres: uma rua, um bairro ou um lugar.");
    }
}
