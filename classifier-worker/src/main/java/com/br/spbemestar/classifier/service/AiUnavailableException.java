package com.br.spbemestar.classifier.service;

public class AiUnavailableException extends RuntimeException {

    private final String reason;

    public AiUnavailableException(String reason, String message) {
        super(message);
        this.reason = reason;
    }

    public String reason() {
        return reason;
    }
}
