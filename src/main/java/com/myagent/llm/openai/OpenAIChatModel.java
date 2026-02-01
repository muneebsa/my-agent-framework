package com.myagent.llm.openai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.myagent.admin.LLMRequestLog;
import com.myagent.admin.RequestLogService;
import com.myagent.llm.ChatMessage;
import com.myagent.llm.ChatModel;
import com.myagent.llm.ChatResult;
import com.myagent.tools.ToolDefinition;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * @author Muneeb Ahmad
 */
public class OpenAIChatModel implements ChatModel {

    private static final Logger log = LoggerFactory.getLogger(OpenAIChatModel.class);
    private static final MediaType JSON = MediaType.parse("application/json");
    private static final String BASE_URL = "https://api.openai.com/v1";

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String apiKey;
    private final String model;
    private String runId;
    private String agentName;

    public OpenAIChatModel(String apiKey, String model) {
        this.apiKey = apiKey;
        this.model = model;
    }

    public void setRunId(String runId) {
        this.runId = runId;
    }

    public void setAgentName(String agentName) {
        this.agentName = agentName;
    }

    @Override
    public ChatResult invoke(List<ChatMessage> messages) {
        return invoke(messages, null);
    }

    @Override
    public ChatResult invoke(List<ChatMessage> messages, List<ToolDefinition> tools) {
        Instant start = Instant.now();
        String requestBody = null;
        String responseBody = null;

        try {
            Map<String, Object> requestMap = new HashMap<>();
            requestMap.put("model", model);
            requestMap.put("messages", messages.stream().map(ChatMessage::toMap).toList());

            if (tools != null && !tools.isEmpty()) {
                requestMap.put("tools", tools.stream()
                        .map(ToolDefinition::toOpenAIFormat)
                        .toList());
            }

            requestBody = objectMapper.writeValueAsString(requestMap);

            Request request = new Request.Builder()
                    .url(BASE_URL + "/chat/completions")
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(requestBody, JSON))
                    .build();

            try (Response response = client.newCall(request).execute()) {
                responseBody = response.body() != null ? response.body().string() : null;

                if (!response.isSuccessful()) {
                    throw new RuntimeException("OpenAI API error: " + response.code() + " - " + responseBody);
                }

                ChatResult result = parseResponse(responseBody);

                // Log successful request
                logRequest(start, messages.size(), tools, result, requestBody, responseBody, null);

                return result;
            }
        } catch (Exception e) {
            log.error("Error calling OpenAI API", e);
            logRequest(start, messages.size(), tools, null, requestBody, responseBody, e.getMessage());
            throw new RuntimeException("Failed to call OpenAI API", e);
        }
    }

    private void logRequest(Instant start, int messageCount, List<ToolDefinition> tools,
                            ChatResult result, String requestBody, String responseBody, String error) {
        long duration = java.time.Duration.between(start, Instant.now()).toMillis();
        RequestLogService.getInstance().log(new LLMRequestLog(
                UUID.randomUUID().toString(),
                runId,
                agentName,
                start,
                duration,
                model,
                messageCount,
                result != null && result.usage() != null ? result.usage().promptTokens() : 0,
                result != null && result.usage() != null ? result.usage().completionTokens() : 0,
                tools != null ? tools.size() : 0,
                result != null && result.hasToolCalls(),
                requestBody,
                responseBody,
                error
        ));
    }

    private ChatResult parseResponse(String responseBody) throws IOException {
        JsonNode root = objectMapper.readTree(responseBody);
        JsonNode choice = root.path("choices").get(0);
        JsonNode message = choice.path("message");

        String content = message.has("content") && !message.get("content").isNull()
                ? message.get("content").asText()
                : null;

        List<ChatMessage.ToolCall> toolCalls = null;
        if (message.has("tool_calls") && message.get("tool_calls").isArray()) {
            toolCalls = new ArrayList<>();
            for (JsonNode tc : message.get("tool_calls")) {
                toolCalls.add(new ChatMessage.ToolCall(
                        tc.get("id").asText(),
                        tc.get("type").asText(),
                        new ChatMessage.FunctionCall(
                                tc.path("function").get("name").asText(),
                                tc.path("function").get("arguments").asText()
                        )
                ));
            }
        }

        ChatResult.Usage usage = null;
        if (root.has("usage")) {
            JsonNode usageNode = root.get("usage");
            usage = new ChatResult.Usage(
                    usageNode.get("prompt_tokens").asInt(),
                    usageNode.get("completion_tokens").asInt(),
                    usageNode.get("total_tokens").asInt()
            );
        }

        return new ChatResult(
                content,
                toolCalls,
                usage,
                choice.get("finish_reason").asText(),
                root.get("model").asText()
        );
    }

    @Override
    public String getModelName() {
        return model;
    }

    public void shutdown() {
        client.dispatcher().executorService().shutdown();
        client.connectionPool().evictAll();
        try {
            client.dispatcher().executorService().awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
