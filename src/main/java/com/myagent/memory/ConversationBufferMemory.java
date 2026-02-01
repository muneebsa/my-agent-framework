package com.myagent.memory;

import com.myagent.llm.ChatMessage;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/**
 * Memory that keeps the last N messages (sliding window).
 *
 * @author Muneeb Ahmad
 */
public class ConversationBufferMemory implements Memory {

    private final int maxMessages;
    private final LinkedList<ChatMessage> messages;

    public ConversationBufferMemory(int maxMessages) {
        this.maxMessages = maxMessages;
        this.messages = new LinkedList<>();
    }

    public ConversationBufferMemory() {
        this(10);
    }

    @Override
    public List<ChatMessage> getMessages() {
        return new ArrayList<>(messages);
    }

    @Override
    public void addMessage(ChatMessage message) {
        messages.addLast(message);
        while (messages.size() > maxMessages) {
            messages.removeFirst();
        }
    }

    @Override
    public void clear() {
        messages.clear();
    }

    public int getMaxMessages() {
        return maxMessages;
    }

    public int getCurrentSize() {
        return messages.size();
    }
}
