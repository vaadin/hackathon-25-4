package com.vaadin.securitystatus.team.assistant;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import com.vaadin.flow.component.ai.common.AIAttachment;
import com.vaadin.flow.component.ai.common.ChatMessage;
import com.vaadin.flow.component.ai.provider.LLMProvider;

import reactor.core.publisher.Flux;

/**
 * A provider that hands every request to a listener before passing it on, so
 * the diagnostics view can show what went to the model, D-283.
 */
final class RecordingLLMProvider implements LLMProvider {

    private final LLMProvider delegate;
    private final Consumer<LLMRequest> sent;

    RecordingLLMProvider(LLMProvider delegate, Consumer<LLMRequest> sent) {
        this.delegate = delegate;
        this.sent = sent;
    }

    @Override
    public Flux<String> stream(LLMRequest request) {
        sent.accept(request);
        return delegate.stream(request);
    }

    @Override
    public void setHistory(List<ChatMessage> history, Map<String, List<AIAttachment>> attachmentsByMessageId) {
        delegate.setHistory(history, attachmentsByMessageId);
    }
}
