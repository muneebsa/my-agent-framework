package com.myagent.memory;

import com.myagent.llm.ChatMessage;

import java.util.List;
import java.util.Map;

/**
 * Interface for conversation memory.
 *
 * @author Muneeb Ahmad
 */
public interface Memory {

    /**
     * Get all stored messages.
     */
    List<ChatMessage> getMessages();

    /**
     * Add a message to memory.
     */
    void addMessage(ChatMessage message);

    /**
     * Add a user message.
     */
    default void addUserMessage(String content) {
        addMessage(ChatMessage.user(content));
    }

    /**
     * Add an assistant message.
     */
    default void addAssistantMessage(String content) {
        addMessage(ChatMessage.assistant(content));
    }

    /**
     * Clear all messages.
     */
    void clear();

    /**
     * Get memory variables as a map (for prompt templates).
     */
    default Map<String, Object> getVariables() {
        StringBuilder history = new StringBuilder();
        for (ChatMessage msg : getMessages()) {
            history.append(msg.role().getValue()).append(": ").append(msg.content()).append("\n");
        }
        return Map.of("history", history.toString().trim());
    }

    /**
     * Load memory from persistent storage.
     */
    default void load() {
        // Default: no-op
    }

    /**
     * Save memory to persistent storage.
     */
    default void save() {
        // Default: no-op
    }
}
