package com.br.spbemestar.classifier.config;

import com.br.spbemestar.classifier.service.OnnxPhotoClassifier;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("classifier")
@RequiredArgsConstructor
public class ClassifierHealthIndicator implements HealthIndicator {

    private final OnnxPhotoClassifier classifier;
    private final ClassifierProperties properties;
    private final AiClassifierProperties ai;

    @Override
    public Health health() {
        return Health.up()
                .withDetail("modelVersion", properties.modelVersion())
                .withDetail("labels", classifier.labels().size())
                .withDetail("inputSize", classifier.inputSize())
                .withDetail("modelSha256", classifier.modelSha256())
                .withDetail("provider", ai.provider().name().toLowerCase())
                .build();
    }
}
