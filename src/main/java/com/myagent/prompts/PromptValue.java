package com.myagent.prompts;

import com.myagent.llm.ChatMessage;

import java.util.List;

/**
 * Represents a rendered prompt that can be converted to messages.
 *
 * @author Muneeb Ahmad
 */
public interface PromptValue {

    /**
     * Get the prompt as a string.
     */
    String toString();

    /**
     * Convert to chat messages.
     */
    List<ChatMessage> toMessages();

    /**
     * Create a simple string prompt value.
     */
    static PromptValue of(String text) {
        return new StringPromptValue(text);
    }

    /**
     * Create a prompt value from messages.
     */
    static PromptValue of(List<ChatMessage> messages) {
        return new ChatPromptValue(messages);
    }

    record StringPromptValue(String text) implements PromptValue {
        @Override
        public String toString() {
            return text;
        }

        @Override
        public List<ChatMessage> toMessages() {
            return List.of(ChatMessage.user(text));
        }
    }

    record ChatPromptValue(List<ChatMessage> messages) implements PromptValue {
        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            for (ChatMessage msg : messages) {
                sb.append(msg.role().getValue()).append(": ").append(msg.content()).append("\n");
            }
            return sb.toString();
        }

        @Override
        public List<ChatMessage> toMessages() {
            return messages;
        }
    }
}
