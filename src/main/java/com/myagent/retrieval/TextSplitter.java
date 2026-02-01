package com.myagent.retrieval;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Splits documents into smaller chunks for embedding.
 *
 * @author Muneeb Ahmad
 */
public class TextSplitter {

    private final int chunkSize;
    private final int chunkOverlap;
    private final String separator;

    public TextSplitter(int chunkSize, int chunkOverlap, String separator) {
        this.chunkSize = chunkSize;
        this.chunkOverlap = chunkOverlap;
        this.separator = separator;
    }

    public TextSplitter(int chunkSize, int chunkOverlap) {
        this(chunkSize, chunkOverlap, "\n\n");
    }

    public TextSplitter() {
        this(1000, 200, "\n\n");
    }

    public static TextSplitter ofChunkSize(int chunkSize) {
        return new TextSplitter(chunkSize, chunkSize / 5);
    }

    public List<Document> split(Document document) {
        List<Document> chunks = new ArrayList<>();
        String content = document.getContent();

        if (content.length() <= chunkSize) {
            chunks.add(document);
            return chunks;
        }

        // First split by separator
        String[] sections = content.split(separator);
        StringBuilder currentChunk = new StringBuilder();
        int chunkIndex = 0;

        for (String section : sections) {
            if (currentChunk.length() + section.length() + separator.length() <= chunkSize) {
                if (currentChunk.length() > 0) {
                    currentChunk.append(separator);
                }
                currentChunk.append(section);
            } else {
                // Save current chunk if not empty
                if (currentChunk.length() > 0) {
                    chunks.add(createChunk(document, currentChunk.toString(), chunkIndex++));
                }

                // Handle sections longer than chunk size
                if (section.length() > chunkSize) {
                    chunks.addAll(splitLongSection(document, section, chunkIndex));
                    chunkIndex = chunks.size();
                    currentChunk = new StringBuilder();
                } else {
                    currentChunk = new StringBuilder(section);
                }
            }
        }

        // Don't forget the last chunk
        if (currentChunk.length() > 0) {
            chunks.add(createChunk(document, currentChunk.toString(), chunkIndex));
        }

        return chunks;
    }

    private List<Document> splitLongSection(Document parent, String section, int startIndex) {
        List<Document> chunks = new ArrayList<>();
        int start = 0;
        int index = startIndex;

        while (start < section.length()) {
            int end = Math.min(start + chunkSize, section.length());
            String chunkText = section.substring(start, end);
            chunks.add(createChunk(parent, chunkText, index++));
            start = end - chunkOverlap;
            if (start < 0) start = end;
        }

        return chunks;
    }

    private Document createChunk(Document parent, String content, int index) {
        Map<String, Object> metadata = new java.util.HashMap<>(parent.getMetadata());
        metadata.put("chunk_index", index);
        metadata.put("parent_id", parent.getId());
        return new Document(UUID.randomUUID().toString(), content.trim(), metadata);
    }

    public List<Document> split(List<Document> documents) {
        List<Document> allChunks = new ArrayList<>();
        for (Document doc : documents) {
            allChunks.addAll(split(doc));
        }
        return allChunks;
    }
}
