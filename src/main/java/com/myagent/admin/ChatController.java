package com.myagent.admin;

import com.myagent.llm.ChatMessage;
import com.myagent.llm.openai.OpenAIChatModel;
import com.myagent.util.Env;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * @author Muneeb Ahmad
 */
@RestController
@RequestMapping("/api")
public class ChatController {

    private final OpenAIChatModel chatModel;

    public ChatController() {
        String apiKey = Env.require("OPENAI_API_KEY");
        this.chatModel = new OpenAIChatModel(apiKey, "gpt-4o-mini");
    }

    @PostMapping("/chat")
    public Map<String, String> chat(@RequestBody Map<String, String> request) {
        String message = request.get("message");
        var result = chatModel.invoke(List.of(ChatMessage.user(message)));
        return Map.of("response", result.getContentOrEmpty());
    }

    @GetMapping("/chat")
    public Map<String, String> chatGet(@RequestParam String message) {
        var result = chatModel.invoke(List.of(ChatMessage.user(message)));
        return Map.of("response", result.getContentOrEmpty());
    }
}
