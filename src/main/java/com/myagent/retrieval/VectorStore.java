package com.myagent.retrieval;

import java.util.List;

/**
 * Interface for vector stores that support similarity search.
 *
 * @author Muneeb Ahmad
 */
public interface VectorStore {

    /**
     * Add documents to the store.
     */
    void addDocuments(List<Document> documents);

    /**
     * Add a single document to the store.
     */
    default void addDocument(Document document) {
        addDocuments(List.of(document));
    }

    /**
     * Search for similar documents.
     */
    List<Document> similaritySearch(String query, int k);

    /**
     * Search for similar documents with a minimum score threshold.
     */
    List<Document> similaritySearch(String query, int k, float minScore);

    /**
     * Search using an embedding vector directly.
     */
    List<Document> similaritySearchByVector(float[] embedding, int k);

    /**
     * Delete documents by their IDs.
     */
    void delete(List<String> ids);

    /**
     * Get the number of documents in the store.
     */
    int size();

    /**
     * Create a retriever from this store.
     */
    default Retriever asRetriever(int k) {
        return new Retriever(this, k);
    }
}
