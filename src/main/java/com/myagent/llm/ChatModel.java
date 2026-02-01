package com.myagent.llm;

import com.myagent.core.Runnable;
import com.myagent.tools.ToolDefinition;

import java.util.List;

/**
 * Interface for chat language models.
 *
 * @author Muneeb Ahmad
 */
public interface ChatModel extends Runnable<List<ChatMessage>, ChatResult> {

    /**
     * Invoke the model with messages.
     */
    @Override
    ChatResult invoke(List<ChatMessage> messages);

    /**
     * Invoke the model with messages and available tools.
     */
    ChatResult invoke(List<ChatMessage> messages, List<ToolDefinition> tools);

    /**
     * Simple invocation with a single user message.
     */
    default ChatResult invoke(String userMessage) {
        return invoke(List.of(ChatMessage.user(userMessage)));
    }

    /**
     * Get the model name.
     */
    String getModelName();

    /**
     * Set the run ID for request tracking.
     */
    default void setRunId(String runId) {
        // Optional - implementations can override
    }

    /**
     * Set the agent name for request tracking.
     */
    default void setAgentName(String agentName) {
        // Optional - implementations can override
    }
}
