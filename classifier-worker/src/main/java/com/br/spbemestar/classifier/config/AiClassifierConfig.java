package com.br.spbemestar.classifier.config;

import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.br.spbemestar.classifier.service.AnthropicVisionClient;
import com.br.spbemestar.classifier.service.CascadePhotoClassifier;
import com.br.spbemestar.classifier.service.ClaudePhotoClassifier;
import com.br.spbemestar.classifier.service.OnnxPhotoClassifier;
import com.br.spbemestar.classifier.service.PhotoClassifier;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Configuration
@EnableConfigurationProperties(AiClassifierProperties.class)
public class AiClassifierConfig {

    @Bean(destroyMethod = "")
    @Primary
    PhotoClassifier photoClassifier(OnnxPhotoClassifier onnx, AiClassifierProperties ai, MeterRegistry meters,
                                    JsonMapper json) {
        if (!ai.usesAi()) {
            return onnx;
        }
        String apiKey = System.getenv("ANTHROPIC_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("CLASSIFIER_PROVIDER=" + ai.provider().name().toLowerCase()
                    + " precisa de ANTHROPIC_API_KEY");
        }
        AnthropicVisionClient vision = new AnthropicVisionClient(AnthropicOkHttpClient.builder()
                .fromEnv()
                .timeout(ai.timeout())
                .maxRetries(1)
                .build());
        ClaudePhotoClassifier claude = new ClaudePhotoClassifier(vision, ai, onnx.labels(), json);
        log.info("Classificação com IA ({}, modelo {}): o ONNX decide sozinho a partir de {}",
                ai.provider(), ai.model(), ai.effectiveThreshold());
        return new CascadePhotoClassifier(onnx, claude, ai.effectiveThreshold(), meters);
    }
}
