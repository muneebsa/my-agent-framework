package com.myagent.examples;

import com.myagent.llm.openai.OpenAIChatModel;
import com.myagent.llm.openai.OpenAIEmbeddings;
import com.myagent.output.StringOutputParser;
import com.myagent.prompts.ChatPromptTemplate;
import com.myagent.retrieval.*;
import com.myagent.util.Env;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

/**
 * Example: Product Q&A with RAG
 * Queries an existing vector store to answer product questions.
 *
 * Run ProductIndexerExample first to create the index, then:
 * Run: mvn exec:java -Dexec.mainClass="com.myagent.examples.ProductQAExample"
 * Requires: OPENAI_API_KEY in .env file or environment variable
 *
 * @author Muneeb Ahmad
 */
public class ProductQAExample {

    private static final Logger log = LoggerFactory.getLogger(ProductQAExample.class);
    private static final Path INDEX_PATH = Path.of("./data/product-index");

    public static void main(String[] args) throws Exception {
        String apiKey = Env.require("OPENAI_API_KEY");

        System.out.println("=== Product Q&A (RAG) ===\n");

        // Check if index exists
        if (!Files.exists(INDEX_PATH)) {
            System.out.println("Index not found at: " + INDEX_PATH.toAbsolutePath());
            System.out.println("Please run ProductIndexerExample first to create the index.");
            return;
        }

        OpenAIChatModel chatModel = new OpenAIChatModel(apiKey, "gpt-4o-mini");
        chatModel.setRunId(UUID.randomUUID().toString().substring(0, 8));
        chatModel.setAgentName("ProductQA");

        OpenAIEmbeddings embeddings = new OpenAIEmbeddings(apiKey);

        // Load existing vector store
        System.out.println("Loading vector store from: " + INDEX_PATH);
        LuceneVectorStore vectorStore = new LuceneVectorStore(embeddings, INDEX_PATH);
        System.out.println("Loaded " + vectorStore.size() + " documents from index\n");

        // Create retriever
        Retriever retriever = vectorStore.asRetriever(3);

        // Create RAG prompt template
        ChatPromptTemplate ragPrompt = ChatPromptTemplate.builder()
                .system("""
                    You are a helpful product assistant. Answer questions based on the following context.

                    When answering:
                    - Infer product capabilities from their features (e.g., RTX graphics = gaming capable)
                    - Consider typical use cases for the hardware and features mentioned
                    - Be helpful and make reasonable connections between features and user needs

                    If you truly cannot find relevant information in the context, say so.

                    Context:
                    {context}
                    """)
                .user("{question}")
                .build();

        // Output parser
        StringOutputParser parser = new StringOutputParser();

        // Test queries
        String[] queries = {
                "What is the TechPro X1 laptop?",
                "How much does the wireless mouse cost?",
                "What's the battery life of the headphones?"
        };

        for (String query : queries) {
            System.out.println("User: " + query);

            // RAG pipeline:
            String context = retriever.retrieveAsString(query);
            var promptValue = ragPrompt.invoke(Map.of("question", query, "context", context));
            var result = chatModel.invoke(promptValue.toMessages());
            String response = parser.invoke(result);

            System.out.println("Agent: " + response);
            System.out.println("---\n");
        }

        vectorStore.close();
        chatModel.shutdown();
        embeddings.shutdown();
        System.exit(0);
    }
}
