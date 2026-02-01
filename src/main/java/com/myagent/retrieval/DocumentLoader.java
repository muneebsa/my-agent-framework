package com.myagent.retrieval;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Loads documents from various file sources.
 *
 * @author Muneeb Ahmad
 */
public class DocumentLoader {

    private static final Logger log = LoggerFactory.getLogger(DocumentLoader.class);

    public static Document loadFromFile(Path path) throws IOException {
        String content = Files.readString(path);
        String id = UUID.randomUUID().toString();
        Map<String, Object> metadata = Map.of(
                "source", path.toString(),
                "filename", path.getFileName().toString()
        );
        return new Document(id, content, metadata);
    }

    public static List<Document> loadFromDirectory(Path directory) throws IOException {
        return loadFromDirectory(directory, "*.txt");
    }

    public static List<Document> loadFromDirectory(Path directory, String glob) throws IOException {
        List<Document> documents = new ArrayList<>();

        try (DirectoryStream<Path> dirStream = Files.newDirectoryStream(directory, glob)) {
            for (Path path : dirStream) {
                try {
                    documents.add(loadFromFile(path));
                    log.info("Loaded document: {}", path);
                } catch (IOException e) {
                    log.error("Failed to load document: {}", path, e);
                }
            }
        }

        return documents;
    }

    public static Document fromText(String text) {
        return new Document(UUID.randomUUID().toString(), text);
    }

    public static Document fromText(String text, Map<String, Object> metadata) {
        return new Document(UUID.randomUUID().toString(), text, metadata);
    }
}
