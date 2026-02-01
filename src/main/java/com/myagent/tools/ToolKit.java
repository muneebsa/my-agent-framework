package com.myagent.tools;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * A container for a group of related tools.
 * Extend this class and annotate methods with @Tool to create tools.
 *
 * @author Muneeb Ahmad
 */
public abstract class ToolKit {

    private List<ToolDefinition> tools;

    public List<ToolDefinition> getTools() {
        if (tools == null) {
            tools = discoverTools();
        }
        return tools;
    }

    private List<ToolDefinition> discoverTools() {
        List<ToolDefinition> discovered = new ArrayList<>();

        for (Method method : this.getClass().getMethods()) {
            if (method.isAnnotationPresent(Tool.class)) {
                discovered.add(ToolDefinition.fromMethod(method, this));
            }
        }

        return discovered;
    }

    public String getName() {
        return this.getClass().getSimpleName();
    }
}
