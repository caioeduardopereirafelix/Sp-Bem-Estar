package com.br.spbemestar.classifier.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties("classifier.ai")
public record AiClassifierProperties(
        @DefaultValue("onnx") Provider provider,
        @DefaultValue("0.8") double threshold,
        @DefaultValue("claude-opus-5-5") String model,
        @DefaultValue("20s") Duration timeout,
        @DefaultValue("1280") int maxImageSide
) {

    public enum Provider {
        ONNX, CASCADE, CLAUDE
    }

    public boolean usesAi() {
        return provider != Provider.ONNX;
    }

    public double effectiveThreshold() {
        return provider == Provider.CLAUDE ? Double.POSITIVE_INFINITY : threshold;
    }
}
