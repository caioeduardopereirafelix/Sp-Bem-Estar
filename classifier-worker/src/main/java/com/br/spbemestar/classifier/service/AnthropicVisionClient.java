package com.br.spbemestar.classifier.service;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.StopReason;

import java.util.stream.Collectors;

public class AnthropicVisionClient implements VisionClient {

    private final AnthropicClient client;

    public AnthropicVisionClient(AnthropicClient client) {
        this.client = client;
    }

    @Override
    public Reply send(MessageCreateParams params) {
        Message message = client.messages().create(params);
        StopReason stop = message.stopReason().orElse(null);
        String text = message.content().stream()
                .flatMap(block -> block.text().stream())
                .map(block -> block.text())
                .collect(Collectors.joining());
        return new Reply(text, StopReason.REFUSAL.equals(stop), StopReason.MAX_TOKENS.equals(stop));
    }
}
