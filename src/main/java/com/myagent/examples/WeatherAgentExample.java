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

import java.util.Random;

/**
 * Example: Weather Agent
 * Demonstrates tool calling with a simple weather lookup.
 *
 * Run: mvn exec:java -Dexec.mainClass="com.myagent.examples.WeatherAgentExample"
 * Requires: OPENAI_API_KEY in .env file or environment variable
 *
 * @author Muneeb Ahmad
 */
public class WeatherAgentExample {

    private static final Logger log = LoggerFactory.getLogger(WeatherAgentExample.class);

    public static void main(String[] args) {
        String apiKey = Env.require("OPENAI_API_KEY");

        System.out.println("=== Weather Agent Example ===\n");

        OpenAIChatModel chatModel = new OpenAIChatModel(apiKey, "gpt-4o-mini");

        // Create weather toolkit
        WeatherToolkit weatherToolkit = new WeatherToolkit();

        // Create tool executor
        ToolExecutor toolExecutor = new ToolExecutor();
        toolExecutor.registerToolkit(weatherToolkit);

        // Create agent
        ChatAgent agent = ChatAgent.builder()
                .chatModel(chatModel)
                .toolExecutor(toolExecutor)
                .memory(new ConversationBufferMemory(10))
                .systemPrompt("You are a helpful weather assistant. Use the available tools to get weather information.")
                .agentName("WeatherAgent")
                .build();

        // Test queries
        String[] queries = {
                "What's the weather in New York?",
                "How about Tokyo?"
        };

        for (String query : queries) {
            System.out.println("User: " + query);
            String response = agent.invoke(query);
            System.out.println("Agent: " + response);
            System.out.println("---\n");
        }

        chatModel.shutdown();
        System.exit(0);
    }

    public static class WeatherToolkit extends ToolKit {

        private final Random random = new Random();

        @Tool(description = "Get current weather for a city. Returns temperature in Celsius and conditions.")
        public String getWeather(String city) {
            int temp = random.nextInt(30) + 5;
            String[] conditions = {"Sunny", "Cloudy", "Partly Cloudy", "Rainy", "Clear"};
            String condition = conditions[random.nextInt(conditions.length)];
            int humidity = random.nextInt(50) + 30;

            return String.format("Weather in %s: %d°C, %s, Humidity: %d%%",
                    city, temp, condition, humidity);
        }
    }
}
