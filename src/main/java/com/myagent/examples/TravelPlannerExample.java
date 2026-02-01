package com.myagent.examples;

import com.myagent.agents.ChatAgent;
import com.myagent.llm.openai.OpenAIChatModel;
import com.myagent.memory.ConversationBufferMemory;
import com.myagent.tools.Tool;
import com.myagent.tools.ToolExecutor;
import com.myagent.tools.ToolKit;
import com.myagent.util.Env;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.UUID;

/**
 * Example: Multi-Agent Travel Planner
 *
 * Demonstrates 3 specialized agents working together:
 * - Researcher Agent: Researches destinations
 * - Booking Agent: Checks availability
 * - Itinerary Agent: Creates day-by-day plans
 *
 * Run: mvn exec:java -Dexec.mainClass="com.myagent.examples.TravelPlannerExample"
 * Requires: OPENAI_API_KEY in .env file or environment variable
 *
 * @author Muneeb Ahmad
 */
public class TravelPlannerExample {

    private static final Logger log = LoggerFactory.getLogger(TravelPlannerExample.class);

    public static void main(String[] args) {
        String apiKey = Env.require("OPENAI_API_KEY");

        System.out.println("=== Multi-Agent Travel Planner ===\n");

        OpenAIChatModel chatModel = new OpenAIChatModel(apiKey, "gpt-4o-mini");

        // Input
        String destination = "Paris";
        String dates = "June 15-22, 2026";
        String preferences = "art, history, local cuisine";

        System.out.println("Planning trip to: " + destination);
        System.out.println("Dates: " + dates);
        System.out.println("Preferences: " + preferences);
        System.out.println("============================================================\n");

        // Generate shared run ID for all agents in this workflow
        String runId = UUID.randomUUID().toString().substring(0, 8);

        // Create agents
        ChatAgent researcherAgent = createResearcherAgent(chatModel, runId);
        ChatAgent bookingAgent = createBookingAgent(chatModel, runId);
        ChatAgent itineraryAgent = createItineraryAgent(chatModel, runId);

        // Step 1: Research
        System.out.println("--- Step 1: Researcher Agent ---");
        String researchOutput = researcherAgent.invoke(
                String.format("Research %s focusing on %s.", destination, preferences));
        System.out.println("Research complete.\n");

        // Step 2: Booking
        System.out.println("--- Step 2: Booking Agent ---");
        String bookingOutput = bookingAgent.invoke(
                String.format("Check availability for %s during %s.", destination, dates));
        System.out.println("Booking complete.\n");

        // Step 3: Itinerary
        System.out.println("--- Step 3: Itinerary Agent ---");
        String finalPlan = itineraryAgent.invoke(
                String.format("Create a 7-day itinerary for %s based on:\nResearch: %s\nBooking: %s\nPreferences: %s",
                        destination, researchOutput, bookingOutput, preferences));

        // Output
        System.out.println("\n============================================================");
        System.out.println("Final Travel Plan:");
        System.out.println("============================================================");
        System.out.println(finalPlan);

        chatModel.shutdown();
        System.exit(0);
    }

    private static ChatAgent createResearcherAgent(OpenAIChatModel chatModel, String runId) {
        ResearcherToolkit toolkit = new ResearcherToolkit();
        ToolExecutor toolExecutor = new ToolExecutor();
        toolExecutor.registerToolkit(toolkit);

        return ChatAgent.builder()
                .chatModel(chatModel)
                .toolExecutor(toolExecutor)
                .memory(new ConversationBufferMemory(10))
                .systemPrompt("You are a travel researcher. Research destinations and provide detailed information.")
                .maxIterations(5)
                .runId(runId)
                .agentName("ResearcherAgent")
                .build();
    }

    private static ChatAgent createBookingAgent(OpenAIChatModel chatModel, String runId) {
        BookingToolkit toolkit = new BookingToolkit();
        ToolExecutor toolExecutor = new ToolExecutor();
        toolExecutor.registerToolkit(toolkit);

        return ChatAgent.builder()
                .chatModel(chatModel)
                .toolExecutor(toolExecutor)
                .memory(new ConversationBufferMemory(10))
                .systemPrompt("You are a booking specialist. Check availability and recommend hotels and flights.")
                .maxIterations(5)
                .runId(runId)
                .agentName("BookingAgent")
                .build();
    }

    private static ChatAgent createItineraryAgent(OpenAIChatModel chatModel, String runId) {
        return ChatAgent.builder()
                .chatModel(chatModel)
                .toolExecutor(new ToolExecutor())
                .memory(new ConversationBufferMemory(10))
                .systemPrompt("You are an itinerary planner. Create detailed day-by-day travel plans.")
                .maxIterations(3)
                .runId(runId)
                .agentName("ItineraryAgent")
                .build();
    }

    public static class ResearcherToolkit extends ToolKit {

        private static final Map<String, String> TOPICS = Map.ofEntries(
                // Paris
                Map.entry("paris art", "Paris art scene: The Louvre houses 35,000+ works including Mona Lisa. Musée d'Orsay has impressionist masterpieces. Centre Pompidou features modern art."),
                Map.entry("paris history", "Paris history: Founded in 3rd century BC. Notre-Dame built 1163-1345. French Revolution 1789. Eiffel Tower built 1889 for World's Fair."),
                Map.entry("paris cuisine", "Paris cuisine: Famous for croissants, baguettes, and macarons. Must-try: coq au vin, escargot, crêpes. Michelin-starred restaurants abound."),
                Map.entry("paris", "Paris: The City of Light. Features Eiffel Tower, Louvre, Notre-Dame. Best time: April-June. Average cost: $200/day."),
                // Tokyo
                Map.entry("tokyo", "Tokyo: Modern metropolis with ancient temples. Features Shibuya, Senso-ji, Tokyo Tower. Best time: March-May. Average cost: $180/day."),
                // Bali
                Map.entry("bali", "Bali: Indonesian paradise with beaches, temples, and rice terraces. Best time: April-October. Average cost: $100/day.")
        );

        @Tool(description = "Search for travel information about a destination or topic")
        public String searchDestinations(String query) {
            String key = query.toLowerCase();
            // First try exact match
            if (TOPICS.containsKey(key)) {
                return TOPICS.get(key);
            }
            // Then try partial match (most specific first)
            for (var entry : TOPICS.entrySet()) {
                if (key.contains(entry.getKey()) || entry.getKey().contains(key)) {
                    return entry.getValue();
                }
            }
            return String.format("Information about %s: Popular destination with unique culture. Average cost: $150/day.", query);
        }
    }

    public static class BookingToolkit extends ToolKit {

        @Tool(description = "Check hotel and flight availability for a destination and dates")
        public String checkAvailability(String destination, String dates) {
            return String.format("""
                    Availability for %s during %s:

                    Hotels:
                    - Grand Hotel Plaza: $180/night (4.5 stars)
                    - Boutique Hotel Central: $150/night (4.2 stars)

                    Flights (roundtrip):
                    - Air France: $650 (direct)
                    - Delta: $580 (1 stop)
                    """, destination, dates);
        }
    }
}
