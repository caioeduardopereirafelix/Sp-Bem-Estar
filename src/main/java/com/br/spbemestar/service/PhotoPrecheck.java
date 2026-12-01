package com.br.spbemestar.service;

import java.util.Optional;

public interface PhotoPrecheck {

    String NOT_A_PROBLEM = "OTHER";

    String ONNX_FALLBACK = "onnx_fallback";

    Optional<Prediction> classify(byte[] photo, String contentType, String chosenCategory);

    record Prediction(String category, double confidence, String source) {

        public Prediction(String category, double confidence) {
            this(category, confidence, null);
        }
    }
}
