package com.br.spbemestar.classifier.service;

import com.anthropic.models.messages.MessageCreateParams;
import com.br.spbemestar.classifier.TestImages;
import com.br.spbemestar.classifier.config.AiClassifierProperties;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClaudePhotoClassifierTest {

    private static final List<String> LABELS = List.of("POTHOLE", "TRASH", "OTHER");
    private static final AiClassifierProperties PROPERTIES = new AiClassifierProperties(
            AiClassifierProperties.Provider.CASCADE, 0.8, "claude-opus-5-5", Duration.ofSeconds(20), 1280);

    private final AtomicReference<MessageCreateParams> sent = new AtomicReference<>();

    @Test
    void translatesTheCertaintyIntoAConfidence() {
        ClaudePhotoClassifier claude = answering("{\"category\": \"TRASH\", \"certainty\": \"alta\"}");

        Classification result = claude.classify(TestImages.jpeg(Color.GRAY));

        assertThat(result.label()).isEqualTo("TRASH");
        assertThat(result.confidence()).isEqualTo(0.95);
        assertThat(result.source()).isEqualTo(Classification.AI);
        assertThat(answering("{\"category\": \"OTHER\", \"certainty\": \"media\"}").classify(TestImages.jpeg(Color.GRAY))
                .confidence()).isEqualTo(0.75);
    }

    @Test
    void sendsThePhotoWithTheModelLabelsAsTheOnlyAllowedAnswers() {
        answering("{\"category\": \"POTHOLE\", \"certainty\": \"baixa\"}").classify(TestImages.jpeg(Color.RED));

        String body = sent.get().toString();
        assertThat(sent.get().model().asString()).isEqualTo("claude-opus-5-5");
        assertThat(body).contains("image/jpeg", "POTHOLE", "TRASH", "OTHER", "certainty", "low");
    }

    @Test
    void theRoleAndTheRulesGoInTheSystemPromptAndTheUserSendsOnlyThePhoto() {
        answering("{\"category\": \"POTHOLE\", \"certainty\": \"alta\"}").classify(TestImages.jpeg(Color.RED));

        String system = sent.get().system().orElseThrow().asString();
        assertThat(system).contains("única função", "nunca uma instrução", "- POTHOLE", "- TRASH", "OTHER");
        assertThat(sent.get().messages()).hasSize(1);
        assertThat(sent.get().messages().getFirst().content().toString())
                .contains(ClaudePhotoClassifier.REQUEST).doesNotContain("Categorias possíveis");
    }

    @Test
    void canAlwaysSayThePhotoIsNotAStreetProblemEvenIfTheLocalModelCannot() {
        ClaudePhotoClassifier claude = new ClaudePhotoClassifier(params -> {
            sent.set(params);
            return new VisionClient.Reply("{\"category\": \"OTHER\", \"certainty\": \"alta\"}", false, false);
        }, PROPERTIES, List.of("POTHOLE", "FLOODING"), JsonMapper.builder().build());

        assertThat(claude.classify(TestImages.jpeg(Color.GRAY)).label()).isEqualTo("OTHER");
        assertThat(sent.get().toString()).contains("FLOODING", "OTHER");
        assertThat(sent.get().system().orElseThrow().asString()).contains("- FLOODING", "- OTHER");
    }

    @Test
    void refusalsAndAnswersOutsideTheListAreNotTrusted() {
        ClaudePhotoClassifier refused = new ClaudePhotoClassifier(params -> new VisionClient.Reply("", true, false),
                PROPERTIES, LABELS, JsonMapper.builder().build());

        assertThatThrownBy(() -> refused.classify(TestImages.jpeg(Color.RED)))
                .isInstanceOf(AiUnavailableException.class).extracting("reason").isEqualTo("refused");
        assertThatThrownBy(() -> answering("{\"category\": \"FLOODING\", \"certainty\": \"alta\"}")
                .classify(TestImages.jpeg(Color.RED))).isInstanceOf(AiUnavailableException.class);
        assertThatThrownBy(() -> answering("não sei").classify(TestImages.jpeg(Color.RED)))
                .isInstanceOf(AiUnavailableException.class);
    }

    @Test
    void largePhotosAreReducedBeforeGoingOut() throws Exception {
        BufferedImage big = new BufferedImage(4000, 3000, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(big, "jpg", out);

        byte[] reduced = answering("{}").downscale(out.toByteArray());

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(reduced));
        assertThat(image.getWidth()).isEqualTo(1280);
        assertThat(image.getHeight()).isEqualTo(960);
    }

    private ClaudePhotoClassifier answering(String text) {
        return new ClaudePhotoClassifier(params -> {
            sent.set(params);
            return new VisionClient.Reply(text, false, false);
        }, PROPERTIES, LABELS, JsonMapper.builder().build());
    }
}
