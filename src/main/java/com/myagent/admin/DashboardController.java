package com.myagent.admin;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * @author Muneeb Ahmad
 */
@Controller
@RequestMapping("/admin")
public class DashboardController {

    private final RequestLogService logService = RequestLogService.getInstance();

    @GetMapping({"", "/"})
    public String dashboard(Model model) {
        model.addAttribute("logs", logService.getAllLogs());
        model.addAttribute("totalRequests", logService.getTotalRequests());
        model.addAttribute("promptTokens", logService.getPromptTokens());
        model.addAttribute("completionTokens", logService.getCompletionTokens());
        model.addAttribute("totalTokens", logService.getTotalTokens());
        model.addAttribute("errorCount", logService.getErrorCount());
        model.addAttribute("avgDuration", String.format("%.0f", logService.getAverageDuration()));
        return "dashboard";
    }

    @GetMapping("/request/{id}")
    public String requestDetail(@PathVariable String id, Model model) {
        var logs = logService.getAllLogs();
        var logOptional = logs.stream().filter(l -> l.id().equals(id)).findFirst();
        if (logOptional.isEmpty()) {
            return "redirect:/admin/";
        }

        // Find index and get prev/next
        int index = -1;
        for (int i = 0; i < logs.size(); i++) {
            if (logs.get(i).id().equals(id)) {
                index = i;
                break;
            }
        }

        model.addAttribute("log", logOptional.get());
        model.addAttribute("prevId", index > 0 ? logs.get(index - 1).id() : null);
        model.addAttribute("nextId", index < logs.size() - 1 ? logs.get(index + 1).id() : null);
        model.addAttribute("currentIndex", index + 1);
        model.addAttribute("totalLogs", logs.size());
        return "request-detail";
    }

    @PostMapping("/clear")
    public String clearLogs() {
        logService.clear();
        return "redirect:/admin/";
    }
}
