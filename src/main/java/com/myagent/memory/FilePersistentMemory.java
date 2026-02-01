package com.myagent.memory;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.myagent.llm.ChatMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Memory that persists to a JSON file.
 *
 * @author Muneeb Ahmad
 */
public class FilePersistentMemory implements Memory {

    private static final Logger log = LoggerFactory.getLogger(FilePersistentMemory.class);

    private final Path filePath;
    private final ObjectMapper objectMapper;
    private final int maxMessages;
    private final List<ChatMessage> messages;

    public FilePersistentMemory(Path filePath) {
        this(filePath, new ObjectMapper(), 100);
    }

    public FilePersistentMemory(Path filePath, int maxMessages) {
        this(filePath, new ObjectMapper(), maxMessages);
    }

    public FilePersistentMemory(Path filePath, ObjectMapper objectMapper, int maxMessages) {
        this.filePath = filePath;
        this.objectMapper = objectMapper;
        this.maxMessages = maxMessages;
        this.messages = new ArrayList<>();
        load();
    }

    public FilePersistentMemory(Path filePath, ObjectMapper objectMapper) {
        this(filePath, objectMapper, 100);
    }

    @Override
    public List<ChatMessage> getMessages() {
        return new ArrayList<>(messages);
    }

    @Override
    public void addMessage(ChatMessage message) {
        messages.add(message);
        while (messages.size() > maxMessages) {
            messages.remove(0);
        }
        save();
    }

    @Override
    public void clear() {
        messages.clear();
        save();
    }

    @Override
    public void load() {
        if (!Files.exists(filePath)) {
            return;
        }

        try {
            String json = Files.readString(filePath);
            List<Map<String, Object>> rawMessages = objectMapper.readValue(
                    json,
                    new TypeReference<List<Map<String, Object>>>() {}
            );

            messages.clear();
            for (Map<String, Object> raw : rawMessages) {
                String role = (String) raw.get("role");
                String content = (String) raw.get("content");
                ChatMessage.Role msgRole = ChatMessage.Role.valueOf(role.toUpperCase());
                messages.add(new ChatMessage(msgRole, content));
            }

            log.info("Loaded {} messages from {}", messages.size(), filePath);

        } catch (IOException e) {
            log.error("Failed to load memory from {}", filePath, e);
        }
    }

    @Override
    public void save() {
        try {
            Files.createDirectories(filePath.getParent());

            List<Map<String, String>> rawMessages = messages.stream()
                    .map(msg -> Map.of(
                            "role", msg.role().getValue(),
                            "content", msg.content() != null ? msg.content() : ""
                    ))
                    .toList();

            String json = objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValueAsString(rawMessages);

            Files.writeString(filePath, json);
            log.debug("Saved {} messages to {}", messages.size(), filePath);

        } catch (IOException e) {
            log.error("Failed to save memory to {}", filePath, e);
        }
    }

    public Path getFilePath() {
        return filePath;
    }
}
