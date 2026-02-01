package com.myagent.output;

import com.myagent.llm.ChatResult;

/**
 * Simple parser that extracts string content from chat results.
 *
 * @author Muneeb Ahmad
 */
public class StringOutputParser implements OutputParser<String> {

    @Override
    public String invoke(ChatResult result) {
        return result.getContentOrEmpty();
    }

    @Override
    public String parse(String text) {
        return text != null ? text.trim() : "";
    }
}
