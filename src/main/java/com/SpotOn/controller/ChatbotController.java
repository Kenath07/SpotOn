package com.SpotOn.controller;

import com.SpotOn.model.ChatbotMessage;
import com.SpotOn.service.ChatbotService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/chatbot")
@CrossOrigin(origins = "*")
public class ChatbotController {
    
    @Autowired
    private ChatbotService chatbotService;
    
    /**
     * Process user message and return bot response
     */
    @PostMapping("/message")
    public ResponseEntity<Map<String, Object>> sendMessage(
            @RequestBody Map<String, String> request,
            HttpSession session) {
        
        try {
            String userMessage = request.get("message");
            Long userId = (Long) session.getAttribute("userId");
            
            if (userMessage == null || userMessage.trim().isEmpty()) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("error", "Message cannot be empty");
                return ResponseEntity.badRequest().body(errorResponse);
            }
            
            // Process message through chatbot service
            ChatbotMessage chatMessage = chatbotService.processMessage(userMessage, userId);
            
            // Build response
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("userMessage", chatMessage.getUserMessage());
            response.put("botResponse", chatMessage.getBotResponse());
            response.put("category", chatMessage.getCategory());
            response.put("timestamp", chatMessage.getCreatedAt());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("error", "Failed to process message: " + e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }
    
    /**
     * Get user's chat history
     */
    @GetMapping("/history")
    public ResponseEntity<Map<String, Object>> getChatHistory(HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            
            if (userId == null) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("error", "User not logged in");
                return ResponseEntity.status(401).body(response);
            }
            
            Map<String, Object> stats = chatbotService.getUserChatStatistics(userId);
            stats.put("success", true);
            
            return ResponseEntity.ok(stats);
            
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("error", "Failed to retrieve chat history: " + e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }
    
    /**
     * Get all FAQ categories and questions
     */
    @GetMapping("/faq")
    public ResponseEntity<Map<String, Object>> getFAQ() {
        try {
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("faqs", chatbotService.getFAQCategories());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("error", "Failed to retrieve FAQ: " + e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }
    
    /**
     * Search FAQ by keyword
     */
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> searchFAQ(@RequestParam String query) {
        try {
            if (query == null || query.trim().isEmpty()) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("error", "Search query cannot be empty");
                return ResponseEntity.badRequest().body(response);
            }
            
            // Process as if user asked a question
            ChatbotMessage dummyMessage = chatbotService.processMessage(query, null);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("query", query);
            response.put("result", dummyMessage.getBotResponse());
            response.put("category", dummyMessage.getCategory());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("error", "Failed to search FAQ: " + e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }
}
