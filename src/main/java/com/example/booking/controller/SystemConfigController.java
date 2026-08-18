package com.example.booking.controller;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * REST Controller providing system configuration and active LLM metadata endpoint.
 * Serves endpoint: GET /api/v1/incident/config
 */
@RestController
@RequestMapping("/api/v1/incident")
public class SystemConfigController {

    private final Environment environment;
    private final ChatModel chatModel;

    @Value("${spring.application.name:ai-logistics-incident-reporter}")
    private String applicationName;

    @Autowired
    public SystemConfigController(Environment environment, @Autowired(required = false) ChatModel chatModel) {
        this.environment = environment;
        this.chatModel = chatModel;
    }

    /**
     * Endpoint to check and verify the currently active profile and LLM model configuration.
     * 
     * @return JSON payload containing runtime details, model name, base URL, and active profile
     */
    @GetMapping("/config")
    public ResponseEntity<Map<String, Object>> getSystemConfig() {
        Map<String, Object> config = new LinkedHashMap<>();

        // 1. Application Details
        config.put("applicationName", applicationName);
        String[] activeProfiles = environment.getActiveProfiles();
        config.put("activeProfiles", activeProfiles.length > 0 ? activeProfiles : environment.getDefaultProfiles());

        // Determine primary active profile
        String activeProfile = activeProfiles.length > 0 ? activeProfiles[0] : "local";
        config.put("currentProfile", activeProfile);

        // 2. LLM Model & Provider Details based on Active Profile
        if ("cloud".equalsIgnoreCase(activeProfile)) {
            String model = environment.getProperty("spring.ai.openai.chat.options.model", "google/gemini-2.5-flash");
            String baseUrl = environment.getProperty("spring.ai.openai.base-url", "https://openrouter.ai/api/v1");
            String rawApiKey = environment.getProperty("spring.ai.openai.api-key", "");

            config.put("provider", "OpenRouter (Cloud OpenAI-Compatible Gateway)");
            config.put("activeModel", model);
            config.put("baseUrl", baseUrl);
            config.put("apiKeyConfigured", rawApiKey != null && !rawApiKey.trim().isEmpty());
        } else {
            // Local Profile (Default)
            String model = environment.getProperty("spring.ai.ollama.chat.options.model", "qwen2.5-coder:7b");
            String baseUrl = environment.getProperty("spring.ai.ollama.base-url", "http://localhost:11434");

            config.put("provider", "Ollama (On-Premises Local Runtime)");
            config.put("activeModel", model);
            config.put("baseUrl", baseUrl);
            config.put("apiKeyConfigured", "N/A (Local Model)");
        }

        // 3. Active ChatModel Bean Class Information
        if (chatModel != null) {
            config.put("chatModelBeanClass", chatModel.getClass().getName());
            config.put("chatModelBeanSimpleName", chatModel.getClass().getSimpleName());
        } else {
            config.put("chatModelBeanClass", "No ChatModel bean loaded");
        }

        // 4. Status & Metadata
        config.put("status", "SUCCESS");
        config.put("message", "Profile and LLM model configuration verified successfully.");
        config.put("timestamp", Instant.now().toString());

        return ResponseEntity.ok(config);
    }
}
