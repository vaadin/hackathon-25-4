package com.vaadin.securitystatus.team.assistant;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.support.StaticApplicationContext;

/** D-281: a model built by the ai profile counts as live only when it was given a key. */
class AssistantProvidersTest {

    @Test
    void a_model_without_a_key_is_not_live_and_with_one_it_is() {
        var context = new StaticApplicationContext();
        ChatModel model = prompt -> {
            throw new IllegalStateException("not called");
        };
        context.getBeanFactory().registerSingleton("model", model);

        assertThat(new AssistantProviders(context.getBeanProvider(ChatModel.class), true, false, "").live()).isFalse();
        assertThat(new AssistantProviders(context.getBeanProvider(ChatModel.class), true, false, " ").live()).isFalse();
        assertThat(new AssistantProviders(context.getBeanProvider(ChatModel.class), true, false, "sk-test").live()).isTrue();
    }
}
