package com.br.spbemestar.classifier.service;

public record Classification(String label, double confidence, String source) {

    public static final String ONNX = "onnx";
    public static final String AI = "ai";
    public static final String ONNX_FALLBACK = "onnx_fallback";

    public Classification(String label, double confidence) {
        this(label, confidence, ONNX);
    }

    public Classification from(String other) {
        return new Classification(label, confidence, other);
    }
}
