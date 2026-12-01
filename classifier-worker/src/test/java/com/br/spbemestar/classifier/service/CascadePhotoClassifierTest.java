package com.br.spbemestar.classifier.service;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class CascadePhotoClassifierTest {

    private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
    private final AtomicInteger aiCalls = new AtomicInteger();
    private final byte[] photo = new byte[]{1};

    @Test
    void aConfidentLocalAnswerDoesNotCallTheAi() {
        Classification result = cascade(new Classification("POTHOLE", 0.91), ok()).classify(photo);

        assertThat(result.label()).isEqualTo("POTHOLE");
        assertThat(aiCalls).hasValue(0);
        assertThat(decided("onnx")).isEqualTo(1);
    }

    @Test
    void aDoubtfulLocalAnswerGoesToTheAi() {
        Classification result = cascade(new Classification("POTHOLE", 0.55), ok()).classify(photo);

        assertThat(result).isEqualTo(new Classification("TRASH", 0.95));
        assertThat(aiCalls).hasValue(1);
        assertThat(decided("ai")).isEqualTo(1);
    }

    @Test
    void aConfidentLocalAnswerThatAgreesWithTheChosenKindDoesNotCallTheAi() {
        Classification result = cascade(new Classification("POTHOLE", 0.91), ok()).classify(photo, "POTHOLE");

        assertThat(result.label()).isEqualTo("POTHOLE");
        assertThat(aiCalls).hasValue(0);
    }

    @Test
    void aConfidentLocalAnswerThatDisagreesWithTheChosenKindGoesToTheAi() {
        Classification result = cascade(new Classification("FLOODING", 0.97), ok()).classify(photo, "SIDEWALK");

        assertThat(result).isEqualTo(new Classification("TRASH", 0.95));
        assertThat(aiCalls).hasValue(1);
        assertThat(decided("ai")).isEqualTo(1);
    }

    @Test
    void withoutTheAiTheLocalAnswerStays() {
        PhotoClassifier down = bytes -> {
            aiCalls.incrementAndGet();
            throw new AiUnavailableException("refused", "recusado");
        };
        PhotoClassifier broken = bytes -> {
            throw new IllegalStateException("rede fora do ar");
        };

        assertThat(cascade(new Classification("POTHOLE", 0.4), down).classify(photo))
                .isEqualTo(new Classification("POTHOLE", 0.4, Classification.ONNX_FALLBACK));
        assertThat(cascade(new Classification("POTHOLE", 0.4), broken).classify(photo).label()).isEqualTo("POTHOLE");
        assertThat(decided("onnx_fallback")).isEqualTo(2);
        assertThat(meters.get("classifier.ai.call").tag("outcome", "refused").timer().count()).isOne();
    }

    private PhotoClassifier ok() {
        return bytes -> {
            aiCalls.incrementAndGet();
            return new Classification("TRASH", 0.95);
        };
    }

    private CascadePhotoClassifier cascade(Classification local, PhotoClassifier ai) {
        return new CascadePhotoClassifier(bytes -> local, ai, 0.8, meters);
    }

    private double decided(String source) {
        return meters.get("classifier.decided.by").tag("source", source).counter().count();
    }
}
