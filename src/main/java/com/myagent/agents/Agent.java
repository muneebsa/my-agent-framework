package com.myagent.agents;

import com.myagent.core.Runnable;

/**
 * Interface for agents that can use tools to accomplish tasks.
 *
 * @author Muneeb Ahmad
 */
public interface Agent extends Runnable<String, String> {

    /**
     * Process user input and return a response.
     */
    @Override
    String invoke(String input);

    /**
     * Get the agent's name.
     */
    default String getName() {
        return this.getClass().getSimpleName();
    }

    /**
     * Reset the agent's state (e.g., clear memory).
     */
    default void reset() {
        // Default: no-op
    }
}
