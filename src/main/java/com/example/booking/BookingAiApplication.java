package com.example.booking;

import org.springframework.ai.autoconfigure.ollama.OllamaAutoConfiguration;
import org.springframework.ai.autoconfigure.openai.OpenAiAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main Spring Boot Application Entry Point.
 * Explicitly excludes default Spring AI AutoConfigurations to allow full control 
 * by ChatModelConfig Hybrid Runtime (@Profile("local") and @Profile("cloud")).
 */
@SpringBootApplication(exclude = {
        OllamaAutoConfiguration.class,
        OpenAiAutoConfiguration.class
})
public class BookingAiApplication {

    public static void main(String[] args) {
        SpringApplication.run(BookingAiApplication.class, args);
    }
}
