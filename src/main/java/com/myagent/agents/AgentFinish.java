package com.myagent.agents;

/**
 * Represents the final response from an agent.
 *
 * @author Muneeb Ahmad
 */
public record AgentFinish(
        String output,
        String log
) {
    public static AgentFinish of(String output) {
        return new AgentFinish(output, "Agent finished with response");
    }
}
