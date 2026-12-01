package com.br.spbemestar.classifier.service;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class CascadePhotoClassifier implements PhotoClassifier {

    private final PhotoClassifier local;
    private final PhotoClassifier ai;
    private final double threshold;
    private final MeterRegistry meters;

    public CascadePhotoClassifier(PhotoClassifier local, PhotoClassifier ai, double threshold, MeterRegistry meters) {
        this.local = local;
        this.ai = ai;
        this.threshold = threshold;
        this.meters = meters;
    }

    @Override
    public Classification classify(byte[] photo) {
        return classify(photo, null);
    }

    @Override
    public Classification classify(byte[] photo, String expectedCategory) {
        Classification first = local.classify(photo);
        boolean agrees = expectedCategory == null || expectedCategory.equals(first.label());
        if (agrees && first.confidence() >= threshold) {
            decided("onnx");
            return first;
        }
        Timer.Sample call = Timer.start(meters);
        try {
            Classification answer = ai.classify(photo);
            call.stop(timer("answered"));
            decided("ai");
            return answer;
        } catch (AiUnavailableException e) {
            call.stop(timer(e.reason()));
            log.warn("IA indisponível ({}), fica a resposta do ONNX: {}", e.reason(), e.getMessage());
            decided("onnx_fallback");
            return first.from(Classification.ONNX_FALLBACK);
        } catch (RuntimeException e) {
            call.stop(timer("error"));
            log.warn("Falha ao consultar a IA, fica a resposta do ONNX: {}", e.toString());
            decided("onnx_fallback");
            return first.from(Classification.ONNX_FALLBACK);
        }
    }

    private void decided(String source) {
        meters.counter("classifier.decided.by", "source", source).increment();
    }

    private Timer timer(String outcome) {
        return Timer.builder("classifier.ai.call")
                .description("Tempo das consultas à IA, por resultado")
                .tag("outcome", outcome)
                .register(meters);
    }
}
