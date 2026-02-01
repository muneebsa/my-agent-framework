package com.myagent.tools;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Represents the definition of a tool including its schema.
 *
 * @author Muneeb Ahmad
 */
public record ToolDefinition(
        String name,
        String description,
        Map<String, PropertySchema> parameters,
        Method method,
        Object instance
) {
    public record PropertySchema(
            String type,
            String description
    ) {}

    public static ToolDefinition fromMethod(Method method, Object instance) {
        Tool annotation = method.getAnnotation(Tool.class);
        if (annotation == null) {
            throw new IllegalArgumentException("Method must be annotated with @Tool: " + method.getName());
        }

        String name = annotation.name().isEmpty() ? method.getName() : annotation.name();
        String description = annotation.description();

        Map<String, PropertySchema> parameters = new LinkedHashMap<>();
        for (Parameter param : method.getParameters()) {
            String paramType = mapJavaTypeToJsonType(param.getType());
            parameters.put(param.getName(), new PropertySchema(paramType, "Parameter: " + param.getName()));
        }

        return new ToolDefinition(name, description, parameters, method, instance);
    }

    private static String mapJavaTypeToJsonType(Class<?> type) {
        if (type == String.class) return "string";
        if (type == int.class || type == Integer.class) return "integer";
        if (type == long.class || type == Long.class) return "integer";
        if (type == double.class || type == Double.class) return "number";
        if (type == float.class || type == Float.class) return "number";
        if (type == boolean.class || type == Boolean.class) return "boolean";
        return "string";
    }

    public Map<String, Object> toOpenAIFormat() {
        Map<String, Object> properties = new LinkedHashMap<>();
        for (Map.Entry<String, PropertySchema> entry : parameters.entrySet()) {
            properties.put(entry.getKey(), Map.of(
                    "type", entry.getValue().type(),
                    "description", entry.getValue().description()
            ));
        }

        Map<String, Object> parametersSchema = new HashMap<>();
        parametersSchema.put("type", "object");
        parametersSchema.put("properties", properties);
        parametersSchema.put("required", parameters.keySet().stream().toList());

        return Map.of(
                "type", "function",
                "function", Map.of(
                        "name", name,
                        "description", description,
                        "parameters", parametersSchema
                )
        );
    }
}
