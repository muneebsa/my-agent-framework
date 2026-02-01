package com.myagent.examples;

import com.myagent.agents.ChatAgent;
import com.myagent.llm.openai.OpenAIChatModel;
import com.myagent.memory.FilePersistentMemory;
import com.myagent.tools.Tool;
import com.myagent.tools.ToolExecutor;
import com.myagent.tools.ToolKit;
import com.myagent.util.Env;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.*;

/**
 * Example: Shopping Assistant with Persistent Memory
 * Demonstrates an agent that remembers user preferences across sessions.
 *
 * Run: mvn exec:java -Dexec.mainClass="com.myagent.examples.ShoppingAssistantExample"
 * Requires: OPENAI_API_KEY in .env file or environment variable
 *
 * @author Muneeb Ahmad
 */
public class ShoppingAssistantExample {

    private static final Logger log = LoggerFactory.getLogger(ShoppingAssistantExample.class);

    public static void main(String[] args) {
        String apiKey = Env.require("OPENAI_API_KEY");

        System.out.println("=== Shopping Assistant Example ===\n");

        OpenAIChatModel chatModel = new OpenAIChatModel(apiKey, "gpt-4o-mini");

        // Create shopping toolkit
        ShoppingToolkit shoppingToolkit = new ShoppingToolkit();

        // Create tool executor
        ToolExecutor toolExecutor = new ToolExecutor();
        toolExecutor.registerToolkit(shoppingToolkit);

        // Create persistent memory
        FilePersistentMemory memory = new FilePersistentMemory(Path.of("./data/profile.json"), 50);

        // Create agent
        ChatAgent agent = ChatAgent.builder()
                .chatModel(chatModel)
                .toolExecutor(toolExecutor)
                .memory(memory)
                .systemPrompt("""
                    You are a helpful shopping assistant. You can:
                    1. Search for products
                    2. Add items to the cart
                    3. Show the cart
                    4. Save user preferences
                    Remember user preferences and provide personalized recommendations.
                    """)
                .agentName("ShoppingAssistant")
                .build();

        // Simulate a shopping session
        String[] interactions = {
                "Hi! I'm looking for a new laptop for programming",
                "Add the TechPro X1 to my cart",
                "What else would you recommend for a programmer?",
                "Show my cart"
        };

        for (String input : interactions) {
            System.out.println("User: " + input);
            String response = agent.invoke(input);
            System.out.println("Agent: " + response);
            System.out.println("---\n");
        }

        System.out.println("Memory saved to: " + memory.getFilePath());

        chatModel.shutdown();
        System.exit(0);
    }

    public static class ShoppingToolkit extends ToolKit {

        private final List<Map<String, Object>> cart = new ArrayList<>();

        private final List<Map<String, Object>> products = List.of(
                Map.of("id", "LAPTOP-X1", "name", "TechPro X1 Laptop", "price", 1299, "category", "electronics"),
                Map.of("id", "MOUSE-EC1", "name", "ErgoComfort Wireless Mouse", "price", 79.99, "category", "accessories"),
                Map.of("id", "HP-SMP1", "name", "SoundMax Pro Headphones", "price", 249, "category", "audio"),
                Map.of("id", "KB-MK1", "name", "MechType Keyboard", "price", 149, "category", "accessories"),
                Map.of("id", "MON-4K1", "name", "UltraView 27\" 4K Monitor", "price", 449, "category", "electronics")
        );

        @Tool(description = "Search for products by keyword or category")
        public String searchProducts(String query) {
            String lowerQuery = query.toLowerCase();

            List<Map<String, Object>> results = products.stream()
                    .filter(p -> {
                        String name = ((String) p.get("name")).toLowerCase();
                        String category = ((String) p.get("category")).toLowerCase();
                        return name.contains(lowerQuery) || category.contains(lowerQuery);
                    })
                    .toList();

            if (results.isEmpty()) {
                return "No products found for: " + query;
            }

            StringBuilder sb = new StringBuilder("Found products:\n");
            for (Map<String, Object> product : results) {
                sb.append(String.format("- %s (ID: %s) - $%.2f\n",
                        product.get("name"), product.get("id"), ((Number) product.get("price")).doubleValue()));
            }
            return sb.toString();
        }

        @Tool(description = "Add a product to the shopping cart by product ID or name")
        public String addToCart(String productIdentifier) {
            String lower = productIdentifier.toLowerCase();

            Optional<Map<String, Object>> product = products.stream()
                    .filter(p -> {
                        String id = ((String) p.get("id")).toLowerCase();
                        String name = ((String) p.get("name")).toLowerCase();
                        return id.equals(lower) || name.contains(lower);
                    })
                    .findFirst();

            if (product.isEmpty()) {
                return "Product not found: " + productIdentifier;
            }

            cart.add(product.get());
            return String.format("Added %s to cart. Cart now has %d item(s).",
                    product.get().get("name"), cart.size());
        }

        @Tool(description = "Show the current shopping cart contents and total")
        public String showCart() {
            if (cart.isEmpty()) {
                return "Your cart is empty.";
            }

            StringBuilder sb = new StringBuilder("Your cart:\n");
            double total = 0;

            for (Map<String, Object> item : cart) {
                double price = ((Number) item.get("price")).doubleValue();
                total += price;
                sb.append(String.format("- %s: $%.2f\n", item.get("name"), price));
            }

            sb.append(String.format("\nTotal: $%.2f", total));
            return sb.toString();
        }

        @Tool(description = "Get product recommendations based on interest")
        public String getRecommendations(String interest) {
            String lower = interest.toLowerCase();

            if (lower.contains("programming") || lower.contains("developer") || lower.contains("laptop")) {
                return """
                    Recommendations for programmers:
                    - TechPro X1 Laptop - Great for development with 32GB RAM
                    - MechType Keyboard - Mechanical keyboard loved by programmers
                    - UltraView 27" 4K Monitor - Extra screen real estate
                    """;
            }

            return "Based on '" + interest + "', check out our top sellers!";
        }
    }
}
