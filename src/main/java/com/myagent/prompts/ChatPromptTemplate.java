package com.myagent.prompts;

import com.myagent.core.Runnable;
import com.myagent.llm.ChatMessage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Template for multi-message chat prompts.
 *
 * @author Muneeb Ahmad
 */
public class ChatPromptTemplate implements Runnable<Map<String, Object>, PromptValue> {

    private final List<MessageTemplate> messageTemplates;

    private ChatPromptTemplate(List<MessageTemplate> messageTemplates) {
        this.messageTemplates = messageTemplates;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static ChatPromptTemplate fromMessages(List<MessageTemplate> templates) {
        return new ChatPromptTemplate(templates);
    }

    @Override
    public PromptValue invoke(Map<String, Object> variables) {
        List<ChatMessage> messages = new ArrayList<>();
        for (MessageTemplate template : messageTemplates) {
            messages.add(template.format(variables));
        }
        return PromptValue.of(messages);
    }

    public List<ChatMessage> formatMessages(Map<String, Object> variables) {
        return invoke(variables).toMessages();
    }

    public record MessageTemplate(ChatMessage.Role role, String template) {

        public ChatMessage format(Map<String, Object> variables) {
            String content = PromptTemplate.of(template).format(variables);
            return new ChatMessage(role, content);
        }

        public static MessageTemplate system(String template) {
            return new MessageTemplate(ChatMessage.Role.SYSTEM, template);
        }

        public static MessageTemplate user(String template) {
            return new MessageTemplate(ChatMessage.Role.USER, template);
        }

        public static MessageTemplate assistant(String template) {
            return new MessageTemplate(ChatMessage.Role.ASSISTANT, template);
        }
    }

    public static class Builder {
        private final List<MessageTemplate> templates = new ArrayList<>();

        public Builder system(String template) {
            templates.add(MessageTemplate.system(template));
            return this;
        }

        public Builder user(String template) {
            templates.add(MessageTemplate.user(template));
            return this;
        }

        public Builder assistant(String template) {
            templates.add(MessageTemplate.assistant(template));
            return this;
        }

        public Builder addMessage(ChatMessage.Role role, String template) {
            templates.add(new MessageTemplate(role, template));
            return this;
        }

        public ChatPromptTemplate build() {
            return new ChatPromptTemplate(templates);
        }
    }
}
