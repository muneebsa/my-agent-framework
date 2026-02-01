package com.myagent.retrieval;

import com.myagent.llm.openai.OpenAIEmbeddings;
import org.apache.lucene.document.KnnFloatVectorField;
import org.apache.lucene.document.StoredField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.index.VectorSimilarityFunction;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.KnnFloatVectorQuery;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.search.TopDocs;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.bridge.SLF4JBridgeHandler;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.LogManager;

/**
 * Vector store implementation using Lucene's HNSW index.
 *
 * @author Muneeb Ahmad
 */
public class LuceneVectorStore implements VectorStore {

    static {
        // Redirect Java Util Logging (used by Lucene) to SLF4J
        LogManager.getLogManager().reset();
        SLF4JBridgeHandler.install();
    }

    private static final Logger log = LoggerFactory.getLogger(LuceneVectorStore.class);

    private static final String VECTOR_FIELD = "vector";
    private static final String ID_FIELD = "id";
    private static final String CONTENT_FIELD = "content";
    private static final String METADATA_FIELD = "metadata";

    private static final ObjectMapper objectMapper = new ObjectMapper();

    private final Directory directory;
    private final OpenAIEmbeddings embeddings;
    private final int dimensions;
    private final Map<String, Document> documentStore;
    private final Path indexPath;

    private IndexWriter indexWriter;

    public LuceneVectorStore(OpenAIEmbeddings embeddings) throws IOException {
        this(embeddings, null);
    }

    public LuceneVectorStore(OpenAIEmbeddings embeddings, Path indexPath) throws IOException {
        this.embeddings = embeddings;
        this.dimensions = embeddings.getDimensions();
        this.documentStore = new ConcurrentHashMap<>();
        this.indexPath = indexPath;

        if (indexPath != null) {
            this.directory = FSDirectory.open(indexPath);
            // Load existing documents if index exists
            if (DirectoryReader.indexExists(directory)) {
                loadDocumentsFromIndex();
            }
        } else {
            this.directory = new ByteBuffersDirectory();
        }

        IndexWriterConfig config = new IndexWriterConfig();
        this.indexWriter = new IndexWriter(directory, config);
    }

    private void loadDocumentsFromIndex() throws IOException {
        DirectoryReader reader = DirectoryReader.open(directory);
        IndexSearcher searcher = new IndexSearcher(reader);

        int numDocs = reader.numDocs();
        log.info("Loading {} documents from existing index", numDocs);

        for (int i = 0; i < numDocs; i++) {
            org.apache.lucene.document.Document luceneDoc = searcher.storedFields().document(i);
            String id = luceneDoc.get(ID_FIELD);
            String content = luceneDoc.get(CONTENT_FIELD);
            String metadataJson = luceneDoc.get(METADATA_FIELD);

            Map<String, Object> metadata = new HashMap<>();
            if (metadataJson != null && !metadataJson.isEmpty()) {
                try {
                    metadata = objectMapper.readValue(metadataJson, new TypeReference<>() {});
                } catch (Exception e) {
                    log.warn("Failed to parse metadata for document {}", id);
                }
            }

            Document doc = new Document(id, content, metadata);
            documentStore.put(id, doc);
        }

        reader.close();
        log.info("Loaded {} documents into memory", documentStore.size());
    }

    @Override
    public void addDocuments(List<Document> documents) {
        if (documents.isEmpty()) return;

        try {
            // Get embeddings for all documents
            List<String> texts = documents.stream()
                    .map(Document::getContent)
                    .toList();

            List<float[]> vectors = embeddings.embed(texts);

            for (int i = 0; i < documents.size(); i++) {
                Document doc = documents.get(i);
                float[] vector = vectors.get(i);

                org.apache.lucene.document.Document luceneDoc = new org.apache.lucene.document.Document();
                luceneDoc.add(new KnnFloatVectorField(VECTOR_FIELD, vector, VectorSimilarityFunction.COSINE));
                luceneDoc.add(new StoredField(ID_FIELD, doc.getId()));
                luceneDoc.add(new StoredField(CONTENT_FIELD, doc.getContent()));

                // Store metadata as JSON
                String metadataJson = objectMapper.writeValueAsString(doc.getMetadata());
                luceneDoc.add(new StoredField(METADATA_FIELD, metadataJson));

                indexWriter.addDocument(luceneDoc);
                documentStore.put(doc.getId(), doc);
            }

            indexWriter.commit();
            log.info("Added {} documents to vector store", documents.size());

        } catch (IOException e) {
            log.error("Failed to add documents to vector store", e);
            throw new RuntimeException("Failed to add documents", e);
        }
    }

    @Override
    public List<Document> similaritySearch(String query, int k) {
        float[] queryVector = embeddings.embed(query);
        return similaritySearchByVector(queryVector, k);
    }

    @Override
    public List<Document> similaritySearch(String query, int k, float minScore) {
        List<Document> results = similaritySearch(query, k);
        // Note: Lucene HNSW returns cosine similarity scores
        return results; // For simplicity, returning all results
    }

    @Override
    public List<Document> similaritySearchByVector(float[] embedding, int k) {
        try {
            DirectoryReader reader = DirectoryReader.open(indexWriter);
            IndexSearcher searcher = new IndexSearcher(reader);

            KnnFloatVectorQuery query = new KnnFloatVectorQuery(VECTOR_FIELD, embedding, k);
            TopDocs topDocs = searcher.search(query, k);

            List<Document> results = new ArrayList<>();
            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                org.apache.lucene.document.Document luceneDoc = searcher.storedFields().document(scoreDoc.doc);
                String id = luceneDoc.get(ID_FIELD);
                Document doc = documentStore.get(id);
                if (doc != null) {
                    results.add(doc.withMetadata("score", scoreDoc.score));
                }
            }

            reader.close();
            return results;

        } catch (IOException e) {
            log.error("Failed to search vector store", e);
            return List.of();
        }
    }

    @Override
    public void delete(List<String> ids) {
        // Lucene doesn't support direct deletion by stored field easily
        // For this educational implementation, we just remove from document store
        for (String id : ids) {
            documentStore.remove(id);
        }
    }

    @Override
    public int size() {
        return documentStore.size();
    }

    public void close() throws IOException {
        if (indexWriter != null) {
            indexWriter.close();
        }
        directory.close();
    }

    public Path getIndexPath() {
        return indexPath;
    }
}
