package com.myagent.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Executes tools by name using reflection.
 *
 * @author Muneeb Ahmad
 */
public class ToolExecutor {

    private static final Logger log = LoggerFactory.getLogger(ToolExecutor.class);

    private final Map<String, ToolDefinition> tools = new HashMap<>();
    private final ObjectMapper objectMapper;

    public ToolExecutor() {
        this(new ObjectMapper());
    }

    public ToolExecutor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public ToolExecutor(ObjectMapper objectMapper, List<ToolDefinition> toolDefinitions) {
        this.objectMapper = objectMapper;
        for (ToolDefinition tool : toolDefinitions) {
            register(tool);
        }
    }

    public void register(ToolDefinition tool) {
        tools.put(tool.name(), tool);
        log.info("Registered tool: {}", tool.name());
    }

    public void registerToolkit(ToolKit toolkit) {
        for (ToolDefinition tool : toolkit.getTools()) {
            register(tool);
        }
    }

    public String execute(String toolName, String argumentsJson) {
        ToolDefinition tool = tools.get(toolName);
        if (tool == null) {
            return "Error: Unknown tool: " + toolName;
        }

        try {
            JsonNode argsNode = objectMapper.readTree(argumentsJson);
            Method method = tool.method();
            Parameter[] params = method.getParameters();
            Object[] args = new Object[params.length];

            for (int i = 0; i < params.length; i++) {
                String paramName = params[i].getName();
                JsonNode valueNode = argsNode.get(paramName);

                if (valueNode == null || valueNode.isNull()) {
                    args[i] = null;
                } else {
                    args[i] = convertValue(valueNode, params[i].getType());
                }
            }

            Object result = method.invoke(tool.instance(), args);
            return result != null ? result.toString() : "null";

        } catch (Exception e) {
            log.error("Error executing tool: {}", toolName, e);
            return "Error executing tool: " + e.getMessage();
        }
    }

    private Object convertValue(JsonNode node, Class<?> type) {
        if (type == String.class) {
            return node.asText();
        } else if (type == int.class || type == Integer.class) {
            return node.asInt();
        } else if (type == long.class || type == Long.class) {
            return node.asLong();
        } else if (type == double.class || type == Double.class) {
            return node.asDouble();
        } else if (type == float.class || type == Float.class) {
            return (float) node.asDouble();
        } else if (type == boolean.class || type == Boolean.class) {
            return node.asBoolean();
        }
        return node.asText();
    }

    public List<ToolDefinition> getTools() {
        return tools.values().stream().toList();
    }

    public ToolDefinition getTool(String name) {
        return tools.get(name);
    }

    public boolean hasTool(String name) {
        return tools.containsKey(name);
    }
}
