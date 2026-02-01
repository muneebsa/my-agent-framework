package com.myagent.retrieval;

import java.util.HashMap;
import java.util.Map;

/**
 * Represents a document with content and metadata.
 *
 * @author Muneeb Ahmad
 */
public class Document {

    private final String id;
    private final String content;
    private final Map<String, Object> metadata;

    public Document(String id, String content, Map<String, Object> metadata) {
        this.id = id;
        this.content = content;
        this.metadata = metadata != null ? new HashMap<>(metadata) : new HashMap<>();
    }

    public Document(String id, String content) {
        this(id, content, null);
    }

    public String getId() {
        return id;
    }

    public String getContent() {
        return content;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public Object getMetadata(String key) {
        return metadata.get(key);
    }

    public Document withMetadata(String key, Object value) {
        Map<String, Object> newMetadata = new HashMap<>(metadata);
        newMetadata.put(key, value);
        return new Document(id, content, newMetadata);
    }

    @Override
    public String toString() {
        return "Document{id='" + id + "', content='" +
                (content.length() > 100 ? content.substring(0, 100) + "..." : content) +
                "', metadata=" + metadata + "}";
    }
}
