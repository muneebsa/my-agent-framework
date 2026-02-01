package com.myagent.agents;

import com.myagent.llm.ChatMessage;
import com.myagent.llm.ChatModel;
import com.myagent.llm.ChatResult;
import com.myagent.memory.Memory;
import com.myagent.tools.ToolDefinition;
import com.myagent.tools.ToolExecutor;
import com.myagent.tools.ToolKit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A chat-based agent with tool-calling capabilities.
 * Implements the ReAct (Reason + Act) pattern.
 *
 * @author Muneeb Ahmad
 */
public class ChatAgent implements Agent {

    private static final Logger log = LoggerFactory.getLogger(ChatAgent.class);
    private static final int DEFAULT_MAX_ITERATIONS = 10;

    private final ChatModel chatModel;
    private final ToolExecutor toolExecutor;
    private final List<ToolDefinition> tools;
    private final Memory memory;
    private final String systemPrompt;
    private final int maxIterations;
    private final String runId;
    private final String agentName;

    private ChatAgent(Builder builder) {
        this.chatModel = builder.chatModel;
        this.toolExecutor = builder.toolExecutor;
        this.tools = builder.tools;
        this.memory = builder.memory;
        this.systemPrompt = builder.systemPrompt;
        this.maxIterations = builder.maxIterations;
        this.runId = builder.runId;
        this.agentName = builder.agentName;
    }

    @Override
    public String invoke(String input) {
        // Set tracking info on chat model before each invocation
        chatModel.setRunId(runId);
        chatModel.setAgentName(agentName);

        List<ChatMessage> messages = new ArrayList<>();

        // Add system prompt
        if (systemPrompt != null && !systemPrompt.isEmpty()) {
            messages.add(ChatMessage.system(systemPrompt));
        }

        // Add memory messages
        if (memory != null) {
            messages.addAll(memory.getMessages());
        }

        // Add user input
        messages.add(ChatMessage.user(input));

        int iterations = 0;
        while (iterations < maxIterations) {
            iterations++;
            log.debug("Agent iteration {}", iterations);

            // Call LLM
            ChatResult result = chatModel.invoke(messages, tools);

            if (result.hasToolCalls()) {
                // Process tool calls
                messages.add(ChatMessage.assistantWithToolCalls(result.toolCalls()));

                for (ChatMessage.ToolCall toolCall : result.toolCalls()) {
                    String toolName = toolCall.function().name();
                    String toolArgs = toolCall.function().arguments();

                    log.info("Executing tool: {} with args: {}", toolName, toolArgs);

                    String toolResult = toolExecutor.execute(toolName, toolArgs);
                    log.info("Tool result: {}", toolResult);

                    messages.add(ChatMessage.tool(toolCall.id(), toolResult));
                }
            } else {
                // Agent finished
                String response = result.getContentOrEmpty();

                // Save to memory
                if (memory != null) {
                    memory.addMessage(ChatMessage.user(input));
                    memory.addMessage(ChatMessage.assistant(response));
                }

                return response;
            }
        }

        return "Agent reached maximum iterations without completing.";
    }

    @Override
    public void reset() {
        if (memory != null) {
            memory.clear();
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private ChatModel chatModel;
        private ToolExecutor toolExecutor;
        private List<ToolDefinition> tools = new ArrayList<>();
        private Memory memory;
        private String systemPrompt = "You are a helpful assistant with access to tools.";
        private int maxIterations = DEFAULT_MAX_ITERATIONS;
        private String agentName;
        private String runId;

        public Builder chatModel(ChatModel chatModel) {
            this.chatModel = chatModel;
            return this;
        }

        public Builder toolExecutor(ToolExecutor toolExecutor) {
            this.toolExecutor = toolExecutor;
            this.tools = new ArrayList<>(toolExecutor.getTools());
            return this;
        }

        public Builder tools(ToolDefinition... tools) {
            this.tools.addAll(List.of(tools));
            return this;
        }

        public Builder toolkit(ToolKit toolkit) {
            this.tools.addAll(toolkit.getTools());
            return this;
        }

        public Builder memory(Memory memory) {
            this.memory = memory;
            return this;
        }

        public Builder systemPrompt(String systemPrompt) {
            this.systemPrompt = systemPrompt;
            return this;
        }

        public Builder maxIterations(int maxIterations) {
            this.maxIterations = maxIterations;
            return this;
        }

        public Builder agentName(String agentName) {
            this.agentName = agentName;
            return this;
        }

        public Builder runId(String runId) {
            this.runId = runId;
            return this;
        }

        public ChatAgent build() {
            if (chatModel == null) {
                throw new IllegalStateException("ChatModel is required");
            }
            if (toolExecutor == null && !tools.isEmpty()) {
                throw new IllegalStateException("ToolExecutor is required when tools are provided");
            }

            // Generate run ID if not provided
            if (runId == null) {
                runId = UUID.randomUUID().toString().substring(0, 8);
            }

            return new ChatAgent(this);
        }
    }
}
