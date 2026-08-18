package com.example.booking.service;

import com.example.booking.dto.BookingExtraction;
import com.example.booking.entity.BookingEntity;
import com.example.booking.entity.BookingStatus;
import com.example.booking.entity.RoomType;
import com.example.booking.repository.BookingRepository;
import com.example.booking.validation.DefensiveBookingValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * Service responsible for the ETL (Extract, Transform, Load) pipeline:
 * 1. Extract: Uses Spring AI BeanOutputConverter & Structured Output to parse raw text into Java Record.
 * 2. Transform / Validate: Passes extracted record through DefensiveBookingValidator.
 * 3. Load: Persists validated data into Database via Spring Data JPA.
 */
@Service
public class BookingETLService {

    private static final Logger log = LoggerFactory.getLogger(BookingETLService.class);

    private final ChatClient chatClient;
    private final DefensiveBookingValidator validator;
    private final BookingRepository bookingRepository;
    private final ObjectMapper objectMapper;

    /**
     * Constructor Injection for Clean Code & Testability.
     */
    public BookingETLService(ChatClient.Builder chatClientBuilder,
                             DefensiveBookingValidator validator,
                             BookingRepository bookingRepository,
                             ObjectMapper objectMapper) {
        this.chatClient = chatClientBuilder.build();
        this.validator = validator;
        this.bookingRepository = bookingRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Processes raw unstructured booking text (e.g. email or customer chat snippet).
     * 
     * @param rawText Raw text string containing booking information
     * @return Persisted BookingEntity after structured extraction and defensive validation
     */
    @Transactional
    public BookingEntity extractAndSaveBooking(String rawText) {
        log.info("Starting Booking ETL pipeline for raw input length: {} chars", rawText.length());

        // 1. Setup BeanOutputConverter for Java Record BookingExtraction with Spring-configured ObjectMapper
        BeanOutputConverter<BookingExtraction> outputConverter = new BeanOutputConverter<>(BookingExtraction.class, objectMapper);
        String formatInstructions = outputConverter.getFormat();

        // 2. Define System & User Prompts with Format Instructions
        String templateString = """
                You are an expert AI Data Extraction Assistant for a hotel reservation system.
                Analyze the following raw input (email or chat transcript) and extract all booking details accurately.

                RAW INPUT:
                {rawInput}

                {formatInstructions}
                """;

        PromptTemplate promptTemplate = new PromptTemplate(templateString);
        Prompt prompt = promptTemplate.create(Map.of(
                "rawInput", rawText,
                "formatInstructions", formatInstructions
        ));

        log.debug("Sending extraction prompt to LLM...");
        String responseContent = chatClient.prompt(prompt)
                .call()
                .content();

        log.debug("Raw LLM Response: {}", responseContent);

        // 3. Convert LLM Output to BookingExtraction Java Record
        BookingExtraction extraction = outputConverter.convert(responseContent);
        log.info("LLM Extraction completed: {}", extraction);

        // 4. Defensive Validation Layer
        validator.validateOrThrow(extraction);

        // 5. Map Record to JPA Entity
        BookingEntity entity = BookingEntity.builder()
                .customerName(extraction.customerName())
                .customerEmail(extraction.customerEmail())
                .customerPhone(extraction.customerPhone())
                .checkInDate(extraction.checkInDate())
                .checkOutDate(extraction.checkOutDate())
                .numberOfGuests(extraction.numberOfGuests())
                .roomType(RoomType.valueOf(extraction.roomType().toUpperCase().trim()))
                .specialRequests(extraction.specialRequests())
                .status(BookingStatus.CONFIRMED)
                .rawSourceText(rawText.length() > 2000 ? rawText.substring(0, 1997) + "..." : rawText)
                .build();

        // 6. Persistence via Spring Data JPA
        BookingEntity savedEntity = bookingRepository.save(entity);
        log.info("Successfully persisted booking entity with ID: {}", savedEntity.getId());

        return savedEntity;
    }
}
