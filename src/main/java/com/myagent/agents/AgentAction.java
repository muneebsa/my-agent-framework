package com.myagent.agents;

/**
 * Represents a tool call action by the agent.
 *
 * @author Muneeb Ahmad
 */
public record AgentAction(
        String toolCallId,
        String tool,
        String toolInput,
        String log
) {
    public static AgentAction of(String toolCallId, String tool, String toolInput) {
        return new AgentAction(toolCallId, tool, toolInput, "Calling tool: " + tool);
    }
}
