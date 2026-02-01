package com.myagent.llm;

import java.util.List;

/**
 * Result from a chat model invocation.
 *
 * @author Muneeb Ahmad
 */
public record ChatResult(
        String content,
        List<ChatMessage.ToolCall> toolCalls,
        Usage usage,
        String finishReason,
        String model
) {
    public record Usage(
            int promptTokens,
            int completionTokens,
            int totalTokens
    ) {}

    public boolean hasToolCalls() {
        return toolCalls != null && !toolCalls.isEmpty();
    }

    public String getContentOrEmpty() {
        return content != null ? content : "";
    }

    public static ChatResult ofContent(String content) {
        return new ChatResult(content, null, null, "stop", null);
    }

    public static ChatResult ofToolCalls(List<ChatMessage.ToolCall> toolCalls) {
        return new ChatResult(null, toolCalls, null, "tool_calls", null);
    }
}
