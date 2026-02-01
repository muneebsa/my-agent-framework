package com.myagent.output;

import com.myagent.core.Runnable;
import com.myagent.llm.ChatResult;

/**
 * Interface for parsing LLM output into structured data.
 *
 * @author Muneeb Ahmad
 */
public interface OutputParser<T> extends Runnable<ChatResult, T> {

    /**
     * Parse the chat result into the target type.
     */
    @Override
    T invoke(ChatResult result);

    /**
     * Parse a string directly.
     */
    T parse(String text);

    /**
     * Get format instructions for the LLM.
     */
    default String getFormatInstructions() {
        return "";
    }
}
