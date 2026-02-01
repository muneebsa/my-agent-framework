package com.myagent.llm;

import java.util.List;
import java.util.Map;

/**
 * Represents a chat message with role and content.
 *
 * @author Muneeb Ahmad
 */
public record ChatMessage(
        Role role,
        String content,
        String name,
        List<ToolCall> toolCalls,
        String toolCallId
) {
    public enum Role {
        SYSTEM("system"),
        USER("user"),
        ASSISTANT("assistant"),
        TOOL("tool");

        private final String value;

        Role(String value) {
            this.value = value;
        }

        public String getValue() {
            return value;
        }
    }

    public record ToolCall(
            String id,
            String type,
            FunctionCall function
    ) {}

    public record FunctionCall(
            String name,
            String arguments
    ) {}

    public ChatMessage(Role role, String content) {
        this(role, content, null, null, null);
    }

    public static ChatMessage system(String content) {
        return new ChatMessage(Role.SYSTEM, content);
    }

    public static ChatMessage user(String content) {
        return new ChatMessage(Role.USER, content);
    }

    public static ChatMessage assistant(String content) {
        return new ChatMessage(Role.ASSISTANT, content);
    }

    public static ChatMessage assistantWithToolCalls(List<ToolCall> toolCalls) {
        return new ChatMessage(Role.ASSISTANT, null, null, toolCalls, null);
    }

    public static ChatMessage tool(String toolCallId, String content) {
        return new ChatMessage(Role.TOOL, content, null, null, toolCallId);
    }

    public Map<String, Object> toMap() {
        var map = new java.util.HashMap<String, Object>();
        map.put("role", role.getValue());

        if (content != null) {
            map.put("content", content);
        }
        if (name != null) {
            map.put("name", name);
        }
        if (toolCalls != null && !toolCalls.isEmpty()) {
            map.put("tool_calls", toolCalls.stream()
                    .map(tc -> Map.of(
                            "id", tc.id(),
                            "type", tc.type(),
                            "function", Map.of(
                                    "name", tc.function().name(),
                                    "arguments", tc.function().arguments()
                            )
                    ))
                    .toList());
        }
        if (toolCallId != null) {
            map.put("tool_call_id", toolCallId);
        }

        return map;
    }
}
