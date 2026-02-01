package com.myagent.retrieval;

import com.myagent.core.Runnable;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Retrieves relevant documents from a vector store.
 *
 * @author Muneeb Ahmad
 */
public class Retriever implements Runnable<String, List<Document>> {

    private final VectorStore vectorStore;
    private final int k;

    public Retriever(VectorStore vectorStore, int k) {
        this.vectorStore = vectorStore;
        this.k = k;
    }

    @Override
    public List<Document> invoke(String query) {
        return vectorStore.similaritySearch(query, k);
    }

    public String retrieveAsString(String query) {
        List<Document> docs = invoke(query);
        return docs.stream()
                .map(Document::getContent)
                .collect(Collectors.joining("\n\n---\n\n"));
    }

    public Runnable<String, String> asStringRetriever() {
        return this::retrieveAsString;
    }

    public int getK() {
        return k;
    }

    public Retriever withK(int newK) {
        return new Retriever(vectorStore, newK);
    }
}
