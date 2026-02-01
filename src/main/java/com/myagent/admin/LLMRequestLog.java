package com.myagent.admin;

import java.time.Instant;

/**
 * Log entry for an LLM request.
 *
 * @author Muneeb Ahmad
 */
public record LLMRequestLog(
        String id,
        String runId,
        String agentName,
        Instant timestamp,
        long durationMs,
        String model,
        int messageCount,
        int promptTokens,
        int completionTokens,
        int toolCount,
        boolean hasToolCalls,
        String requestBody,
        String responseBody,
        String error
) {
    public boolean isSuccess() {
        return error == null;
    }

    public int totalTokens() {
        return promptTokens + completionTokens;
    }

    public String getShortSummary() {
        if (error != null) {
            return "Error: " + error.substring(0, Math.min(50, error.length()));
        }
        return String.format("%s | %d msgs | %d tokens | %dms",
                model, messageCount, totalTokens(), durationMs);
    }
}
