package com.br.spbemestar.classifier.service;

public interface PhotoClassifier {

    Classification classify(byte[] photo);

    default Classification classify(byte[] photo, String expectedCategory) {
        return classify(photo);
    }
}
