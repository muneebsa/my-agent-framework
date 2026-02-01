package com.myagent.examples;

import com.myagent.llm.openai.OpenAIEmbeddings;
import com.myagent.retrieval.*;
import com.myagent.util.Env;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Example: Product Indexer
 * Creates embeddings and indexes product documents into a vector store.
 *
 * Run: mvn exec:java -Dexec.mainClass="com.myagent.examples.ProductIndexerExample"
 * Requires: OPENAI_API_KEY in .env file or environment variable
 *
 * @author Muneeb Ahmad
 */
public class ProductIndexerExample {

    private static final Logger log = LoggerFactory.getLogger(ProductIndexerExample.class);
    private static final Path INDEX_PATH = Path.of("./data/product-index");

    public static void main(String[] args) throws Exception {
        String apiKey = Env.require("OPENAI_API_KEY");

        System.out.println("=== Product Indexer ===\n");

        OpenAIEmbeddings embeddings = new OpenAIEmbeddings(apiKey);

        // Create sample product documents
        List<Document> documents = createSampleDocuments();
        System.out.println("Created " + documents.size() + " product documents");

        // Split documents into chunks
        TextSplitter splitter = new TextSplitter(500, 50);
        List<Document> chunks = splitter.split(documents);
        System.out.println("Split into " + chunks.size() + " chunks");

        // Create vector store with file-based index
        System.out.println("Creating vector store at: " + INDEX_PATH);
        LuceneVectorStore vectorStore = new LuceneVectorStore(embeddings, INDEX_PATH);

        // Add documents (this creates embeddings via OpenAI API)
        System.out.println("Generating embeddings and indexing...");
        vectorStore.addDocuments(chunks);

        System.out.println("Indexed " + vectorStore.size() + " documents");
        System.out.println("Index saved to: " + INDEX_PATH.toAbsolutePath());

        vectorStore.close();
        embeddings.shutdown();

        System.out.println("\n=== Indexing Complete ===");
        System.out.println("Run ProductQAExample to query the index");
        System.exit(0);
    }

    private static List<Document> createSampleDocuments() {
        return List.of(
                DocumentLoader.fromText("""
                    Product: TechPro X1 Laptop
                    Price: $1,299
                    Category: Electronics/Computers

                    The TechPro X1 is our flagship laptop designed for professionals.
                    Features: 15.6" 4K OLED display, Intel Core i7, 32GB RAM, 1TB SSD,
                    RTX 4060 graphics, 10-hour battery life, Thunderbolt 4 ports.
                    Available in Silver and Space Gray.
                    """, Map.of("product_id", "LAPTOP-X1", "category", "electronics")),

                DocumentLoader.fromText("""
                    Product: ErgoComfort Wireless Mouse
                    Price: $79.99
                    Category: Electronics/Accessories

                    Ergonomic vertical design reduces wrist strain.
                    Features: 4000 DPI sensor, silent clicks, USB-C rechargeable,
                    60-day battery life, Bluetooth 5.0 and 2.4GHz wireless.
                    Available in Black and White.
                    """, Map.of("product_id", "MOUSE-EC1", "category", "accessories")),

                DocumentLoader.fromText("""
                    Product: SoundMax Pro Headphones
                    Price: $249
                    Category: Electronics/Audio

                    Premium wireless headphones with active noise cancellation.
                    Features: 40mm drivers, ANC with transparency mode,
                    30-hour battery life, Bluetooth 5.2, memory foam cushions.
                    Available in Black, White, and Navy Blue.
                    """, Map.of("product_id", "HP-SMP1", "category", "audio")),

                DocumentLoader.fromText("""
                    Product: PowerBank Ultra 20000
                    Price: $59.99
                    Category: Electronics/Accessories

                    High-capacity portable charger. 20,000mAh capacity,
                    65W USB-C Power Delivery, charges laptops/phones/tablets,
                    3 output ports, LED indicator, aluminum finish.
                    """, Map.of("product_id", "PB-U20K", "category", "accessories"))
        );
    }
}
