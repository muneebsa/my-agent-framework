package com.myagent.admin;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/**
 * File-based storage for LLM request logs.
 * Uses JSONL format so logs are shared between standalone examples and Spring Boot dashboard.
 *
 * @author Muneeb Ahmad
 */
@Service
public class RequestLogService {

    private static final Logger log = LoggerFactory.getLogger(RequestLogService.class);
    private static final int MAX_LOGS = 100;
    private static final Path LOG_FILE = Path.of("data/request-logs.jsonl");
    private static final RequestLogService INSTANCE = new RequestLogService();

    private final ObjectMapper objectMapper;

    public RequestLogService() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        ensureDataDirectory();
    }

    public static RequestLogService getInstance() {
        return INSTANCE;
    }

    private void ensureDataDirectory() {
        try {
            Files.createDirectories(LOG_FILE.getParent());
        } catch (IOException e) {
            log.warn("Could not create data directory", e);
        }
    }

    public void log(LLMRequestLog entry) {
        try {
            String json = objectMapper.writeValueAsString(entry);
            Files.writeString(LOG_FILE, json + "\n",
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException e) {
            log.error("Failed to write log entry", e);
        }
    }

    private List<LLMRequestLog> readAllLogs() {
        if (!Files.exists(LOG_FILE)) {
            return new ArrayList<>();
        }
        try {
            List<LLMRequestLog> logs = new ArrayList<>();
            List<String> lines = Files.readAllLines(LOG_FILE);
            for (String line : lines) {
                if (!line.isBlank()) {
                    logs.add(objectMapper.readValue(line, LLMRequestLog.class));
                }
            }
            return logs;
        } catch (IOException e) {
            log.error("Failed to read log file", e);
            return new ArrayList<>();
        }
    }

    public List<LLMRequestLog> getRecentLogs(int limit) {
        List<LLMRequestLog> logs = readAllLogs();
        return logs.subList(0, Math.min(limit, logs.size()));
    }

    public List<LLMRequestLog> getAllLogs() {
        return readAllLogs();
    }

    public Optional<LLMRequestLog> getById(String id) {
        return readAllLogs().stream()
                .filter(entry -> entry.id().equals(id))
                .findFirst();
    }

    public void clear() {
        try {
            Files.deleteIfExists(LOG_FILE);
        } catch (IOException e) {
            log.error("Failed to clear log file", e);
        }
    }

    public int getTotalRequests() {
        return readAllLogs().size();
    }

    public long getTotalTokens() {
        return readAllLogs().stream()
                .mapToLong(LLMRequestLog::totalTokens)
                .sum();
    }

    public long getPromptTokens() {
        return readAllLogs().stream()
                .mapToLong(LLMRequestLog::promptTokens)
                .sum();
    }

    public long getCompletionTokens() {
        return readAllLogs().stream()
                .mapToLong(LLMRequestLog::completionTokens)
                .sum();
    }

    public long getErrorCount() {
        return readAllLogs().stream()
                .filter(entry -> !entry.isSuccess())
                .count();
    }

    public double getAverageDuration() {
        return readAllLogs().stream()
                .mapToLong(LLMRequestLog::durationMs)
                .average()
                .orElse(0.0);
    }
}
