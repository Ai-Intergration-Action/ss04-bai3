package com.example.booking.configuration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaOptions;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;

/**
 * Configuration class supporting Hybrid Runtime LLM Switching.
 * Uses Spring Profiles to alternate between local runtime (Ollama) and cloud runtime (OpenRouter / OpenAI API).
 */
@Configuration
public class ChatModelConfiguration {

    private static final Logger log = LoggerFactory.getLogger(ChatModelConfiguration.class);

    // ==========================================
    // LOCAL PROFILE: Ollama Runtime Configuration
    // ==========================================
    @Configuration
    @Profile("local")
    public static class LocalChatModelConfiguration {

        @Value("${spring.ai.ollama.base-url:http://localhost:11434}")
        private String baseUrl;

        @Value("${spring.ai.ollama.chat.options.model:qwen2.5-coder:7b}")
        private String modelName;

        @Value("${spring.ai.ollama.chat.options.temperature:0.2}")
        private Double defaultTemperature;

        @Bean(name = {"chatModel", "customOllamaChatModel"})
        @Primary
        public ChatModel customOllamaChatModel() {
            log.info("====================================================================");
            log.info("[PROFILE: LOCAL] Initializing Ollama ChatModel at [{}] with model [{}]", baseUrl, modelName);
            log.info("====================================================================");
            
            OllamaApi ollamaApi = new OllamaApi(baseUrl);
            
            OllamaOptions defaultOptions = OllamaOptions.create()
                    .withModel(modelName)
                    .withTemperature(defaultTemperature != null ? defaultTemperature.floatValue() : 0.2f);

            return new OllamaChatModel(ollamaApi, defaultOptions);
        }
    }

    // ==========================================
    // CLOUD PROFILE: OpenRouter Aggregator Configuration (OpenAI Compatible API)
    // ==========================================
    @Configuration
    @Profile("cloud")
    public static class CloudChatModelConfiguration {

        @Value("${spring.ai.openai.base-url:https://openrouter.ai/api/v1}")
        private String baseUrl;

        @Value("${spring.ai.openai.api-key:${ROUTER_API_KEY:}}")
        private String apiKey;

        @Value("${spring.ai.openai.chat.options.model:google/gemini-2.5-flash}")
        private String modelName;

        @Value("${spring.ai.openai.chat.options.temperature:0.5}")
        private Double defaultTemperature;

        @Bean(name = {"chatModel", "customOpenAiChatModel"})
        @Primary
        public ChatModel customOpenAiChatModel() {
            String maskedKey = (apiKey != null && apiKey.length() > 8) 
                    ? apiKey.substring(0, 6) + "..." + apiKey.substring(apiKey.length() - 4) 
                    : (apiKey != null && !apiKey.isBlank() ? "***" : "NOT_CONFIGURED");
            
            log.info("====================================================================");
            log.info("[PROFILE: CLOUD] Initializing OpenRouter ChatModel at [{}] with model [{}] (API Key: {})", 
                    baseUrl, modelName, maskedKey);
            log.info("====================================================================");
            
            OpenAiApi openAiApi = new OpenAiApi(baseUrl, apiKey != null ? apiKey : "");
            
            OpenAiChatOptions defaultOptions = OpenAiChatOptions.builder()
                    .withModel(modelName)
                    .withTemperature(defaultTemperature != null ? defaultTemperature.floatValue() : 0.5f)
                    .build();

            return new OpenAiChatModel(openAiApi, defaultOptions);
        }
    }

    /**
     * Exposes a unified ChatClient.Builder bean constructed from whichever ChatModel bean is active.
     * 
     * @param chatModel Active ChatModel bean (Ollama or OpenAI)
     * @return Configured ChatClient.Builder
     */
    @Bean
    public ChatClient.Builder chatClientBuilder(ChatModel chatModel) {
        log.info("Building unified ChatClient.Builder with active ChatModel implementation: {}", chatModel.getClass().getSimpleName());
        return ChatClient.builder(chatModel);
    }
}
