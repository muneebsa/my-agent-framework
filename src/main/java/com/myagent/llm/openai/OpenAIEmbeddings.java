package com.myagent.llm.openai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * @author Muneeb Ahmad
 */
public class OpenAIEmbeddings {

    private static final Logger log = LoggerFactory.getLogger(OpenAIEmbeddings.class);
    private static final MediaType JSON = MediaType.parse("application/json");
    private static final String BASE_URL = "https://api.openai.com/v1";
    private static final String MODEL = "text-embedding-3-small";
    private static final int DEFAULT_DIMENSIONS = 1024; // Lucene max is 1024

    private final OkHttpClient client = new OkHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String apiKey;
    private final int dimensions;

    public OpenAIEmbeddings(String apiKey) {
        this(apiKey, DEFAULT_DIMENSIONS);
    }

    public OpenAIEmbeddings(String apiKey, int dimensions) {
        this.apiKey = apiKey;
        this.dimensions = dimensions;
    }

    public float[] embed(String text) {
        return embed(List.of(text)).get(0);
    }

    public List<float[]> embed(List<String> texts) {
        try {
            Map<String, Object> requestMap = Map.of(
                    "model", MODEL,
                    "input", texts,
                    "dimensions", dimensions
            );

            String requestBody = objectMapper.writeValueAsString(requestMap);

            Request request = new Request.Builder()
                    .url(BASE_URL + "/embeddings")
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(requestBody, JSON))
                    .build();

            try (Response response = client.newCall(request).execute()) {
                String responseBody = response.body() != null ? response.body().string() : null;

                if (!response.isSuccessful()) {
                    throw new RuntimeException("OpenAI Embeddings API error: " + response.code() + " - " + responseBody);
                }

                return parseEmbeddings(responseBody);
            }
        } catch (IOException e) {
            log.error("Error calling OpenAI Embeddings API", e);
            throw new RuntimeException("Failed to get embeddings", e);
        }
    }

    private List<float[]> parseEmbeddings(String responseBody) throws IOException {
        JsonNode root = objectMapper.readTree(responseBody);
        JsonNode data = root.get("data");

        List<float[]> embeddings = new ArrayList<>();
        for (JsonNode item : data) {
            JsonNode embeddingArray = item.get("embedding");
            float[] embedding = new float[embeddingArray.size()];
            for (int i = 0; i < embeddingArray.size(); i++) {
                embedding[i] = (float) embeddingArray.get(i).asDouble();
            }
            embeddings.add(embedding);
        }

        return embeddings;
    }

    public int getDimensions() {
        return dimensions;
    }

    public String getModelName() {
        return MODEL;
    }

    public void shutdown() {
        client.dispatcher().executorService().shutdown();
        client.connectionPool().evictAll();
        try {
            client.dispatcher().executorService().awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
