package com.myagent.prompts;

import com.myagent.core.Runnable;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Template for string prompts with variable substitution.
 * Variables are specified using {variable_name} syntax.
 *
 * @author Muneeb Ahmad
 */
public class PromptTemplate implements Runnable<Map<String, Object>, PromptValue> {

    private static final Pattern VARIABLE_PATTERN = Pattern.compile("\\{([a-zA-Z_][a-zA-Z0-9_]*)\\}");

    private final String template;
    private final Set<String> inputVariables;

    private PromptTemplate(String template) {
        this.template = template;
        this.inputVariables = extractVariables(template);
    }

    public static PromptTemplate of(String template) {
        return new PromptTemplate(template);
    }

    @Override
    public PromptValue invoke(Map<String, Object> variables) {
        return PromptValue.of(format(variables));
    }

    public String format(Map<String, Object> variables) {
        String result = template;
        for (String varName : inputVariables) {
            Object value = variables.get(varName);
            if (value == null) {
                throw new IllegalArgumentException("Missing required variable: " + varName);
            }
            result = result.replace("{" + varName + "}", value.toString());
        }
        return result;
    }

    public Set<String> getInputVariables() {
        return new HashSet<>(inputVariables);
    }

    public String getTemplate() {
        return template;
    }

    private static Set<String> extractVariables(String template) {
        Set<String> variables = new HashSet<>();
        Matcher matcher = VARIABLE_PATTERN.matcher(template);
        while (matcher.find()) {
            variables.add(matcher.group(1));
        }
        return variables;
    }

    public PromptTemplate partial(Map<String, Object> partialVariables) {
        String partiallyFilledTemplate = template;
        for (Map.Entry<String, Object> entry : partialVariables.entrySet()) {
            partiallyFilledTemplate = partiallyFilledTemplate.replace(
                    "{" + entry.getKey() + "}",
                    entry.getValue().toString()
            );
        }
        return new PromptTemplate(partiallyFilledTemplate);
    }

    @Override
    public String toString() {
        return "PromptTemplate{template='" + template + "', variables=" + inputVariables + "}";
    }
}
