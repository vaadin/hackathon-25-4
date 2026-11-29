package com.vaadin.securitystatus.team.assistant;

import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.vaadin.flow.component.ai.provider.LLMProvider;
import com.vaadin.flow.component.ai.provider.LLMProvider.LLMRequest;
import com.vaadin.flow.component.ai.provider.SpringAILLMProvider;
import com.vaadin.flow.server.VaadinService;

/**
 * Chooses the provider every assistant surface gets, a new one each, since a
 * provider may serve only one orchestrator. The live model when the {@code ai}
 * profile put a {@link ChatModel} on the classpath and the configuration
 * allows it, else the cassette provider, D-136.
 */
@Component
public class AssistantProviders {

    private static final Logger LOG = LoggerFactory.getLogger(AssistantProviders.class);

    private final ObjectProvider<ChatModel> model;
    private final boolean liveAllowed;
    private final boolean recordedAllowed;
    private final boolean keyGiven;

    /**
     * The model counts only with a key: Spring AI builds the OpenAI model from
     * the {@code ai} profile alone and reads {@code OPENAI_API_KEY} at the first
     * call, so an image built with the model and given no key would offer an
     * assistant that fails at every question, D-281.
     */
    public AssistantProviders(ObjectProvider<ChatModel> model,
            @Value("${securitystatus.assistant.live:true}") boolean liveAllowed,
            @Value("${securitystatus.assistant.recorded:false}") boolean recordedAllowed,
            @Value("${spring.ai.openai.api-key:${OPENAI_API_KEY:}}") String key) {
        this.model = model;
        this.liveAllowed = liveAllowed;
        this.recordedAllowed = recordedAllowed;
        this.keyGiven = !key.isBlank();
        if (live()) {
            LOG.info("Assistant: the live model answers, {}", model.getIfAvailable().getClass().getSimpleName());
        } else {
            LOG.info("Assistant: recorded answers, not offered in production unless recorded={}",
                    recordedAllowed);
        }
    }

    /**
     * Whether the assistant is offered at all. Recorded answers read like a
     * model's, so a production build without a model does not offer them
     * unless {@code securitystatus.assistant.recorded} asks for it, D-236.
     */
    public boolean offered() {
        if (live() || recordedAllowed) {
            return true;
        }
        VaadinService service = VaadinService.getCurrent();
        return service == null || !service.getDeploymentConfiguration().isProductionMode();
    }

    /** Whether the surfaces talk to a real model. */
    public boolean live() {
        return liveAllowed && keyGiven && model.getIfAvailable() != null;
    }

    /**
     * A new provider.
     *
     * @param unrecorded
     *            what the cassette provider says to a question it has no
     *            recording of
     * @param sent
     *            told every request as it goes to the model, D-283
     */
    public LLMProvider create(String unrecorded, Consumer<LLMRequest> sent) {
        ChatModel chat = live() ? model.getIfAvailable() : null;
        // Streaming, the default: the answer arrives through push, which the
        // application already has, and the request thread is never held.
        LLMProvider provider = chat == null ? new CassetteLLMProvider(unrecorded) : new SpringAILLMProvider(chat);
        return new RecordingLLMProvider(provider, sent);
    }
}
