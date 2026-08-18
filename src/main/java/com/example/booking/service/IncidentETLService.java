package com.example.booking.service;

import com.example.booking.dto.IncidentExtraction;
import com.example.booking.entity.IncidentReport;
import com.example.booking.entity.IncidentUrgency;
import com.example.booking.exception.IncidentProcessingException;
import com.example.booking.repository.IncidentReportRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Enterprise Refactored Incident ETL Service.
 * Implements:
 * 1. Markdown Sanitization (cleanJsonMarkdown).
 * 2. Manual Defensive Validation on raw DTO.
 * 3. Strict Transactional Management (@Transactional).
 * 4. Comprehensive SLF4J Context Logging.
 */
@Service
public class IncidentETLService {

    private static final Logger log = LoggerFactory.getLogger(IncidentETLService.class);

    private static final Pattern MARKDOWN_JSON_BLOCK_PATTERN = Pattern.compile("```(?:json)?\\s*([\\s\\S]*?)\\s*```", Pattern.CASE_INSENSITIVE);
    private static final Pattern LICENSE_PLATE_PATTERN = Pattern.compile("^[0-9]{2}[A-Z0-9]{1,3}-[0-9]{3,5}(\\.[0-9]{2})?$");
    private static final Pattern ORDER_CODE_PATTERN = Pattern.compile("^[A-Z0-9_-]{4,30}$", Pattern.CASE_INSENSITIVE);

    private final ChatModel chatModel;
    private final IncidentReportRepository repository;
    private final ObjectMapper objectMapper;
    private final BeanOutputConverter<IncidentExtraction> converter;

    @Autowired
    public IncidentETLService(ChatModel chatModel, 
                              IncidentReportRepository repository,
                              ObjectMapper objectMapper) {
        this.chatModel = chatModel;
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.converter = new BeanOutputConverter<>(IncidentExtraction.class);
    }

    /**
     * Executes the defensive ETL pipeline: Parse AI message -> Sanitize Markdown -> Convert JSON -> Validate DTO -> Map & Save Entity.
     * 
     * @param rawMessage Unstructured incident text sent from driver
     * @return Persisted IncidentReport JPA Entity
     */
    @Transactional(rollbackFor = Exception.class)
    public IncidentReport processReport(String rawMessage) {
        log.info("[ETL_START] Received incident report message from driver: [{}]", rawMessage);

        if (rawMessage == null || rawMessage.trim().isEmpty()) {
            log.error("[ETL_ERROR] Input rawMessage is null or blank.");
            throw new IncidentProcessingException("Driver raw message cannot be null or empty.");
        }

        try {
            // 1. Build Prompt with Spring AI Format Instructions
            String formatInstructions = converter.getFormat();
            String promptText = "Phân tích tin nhắn sự cố giao vận sau đây của tài xế và trích xuất thành định dạng JSON có cấu trúc:\n" 
                    + rawMessage + "\n\n" + formatInstructions;

            Prompt prompt = new Prompt(promptText);
            log.debug("[ETL_AI_CALL] Invoking LLM ChatModel...");

            // 2. Call LLM
            String rawAiResponse = chatModel.call(prompt).getResult().getOutput().getContent();
            log.debug("[ETL_AI_RESPONSE_RAW] Raw AI response:\n{}", rawAiResponse);

            // 3. Sanitize AI Response (Strip markdown code blocks ```json ... ```)
            String sanitizedJson = cleanJsonMarkdown(rawAiResponse);
            log.debug("[ETL_AI_RESPONSE_CLEANED] Sanitized JSON:\n{}", sanitizedJson);

            // 4. Parse sanitized JSON into DTO
            IncidentExtraction dto = parseJsonToDto(sanitizedJson);
            log.info("[ETL_DTO_PARSED] Successfully parsed extraction DTO: orderCode=[{}], plate=[{}], type=[{}], urgency=[{}]",
                    dto.orderCode(), dto.licensePlate(), dto.incidentType(), dto.urgency());

            // 5. Manual Defensive Validation
            validateExtractionDefensively(dto);
            log.info("[ETL_VALIDATION_SUCCESS] Defensive validation passed for order [{}]", dto.orderCode());

            // 6. Map to JPA Entity with safe defaults
            IncidentReport entity = mapToEntity(dto);

            // 7. Persist to Database within Transaction
            IncidentReport savedEntity = repository.save(entity);
            log.info("[ETL_PERSIST_SUCCESS] Persisted IncidentReport entity successfully with ID=[{}] for order=[{}]",
                    savedEntity.getId(), savedEntity.getOrderCode());

            return savedEntity;

        } catch (IncidentProcessingException ex) {
            log.error("[ETL_BUSINESS_ERROR] Incident processing failed: {}", ex.getMessage());
            throw ex;
        } catch (Exception ex) {
            log.error("[ETL_UNEXPECTED_ERROR] Unexpected failure during ETL pipeline for message [{}]: {}", rawMessage, ex.getMessage(), ex);
            throw new IncidentProcessingException("Failed to process incident report: " + ex.getMessage(), ex);
        }
    }

    /**
     * Sanitizes raw AI text output by stripping markdown block wrappers (```json ... ``` or ``` ... ```).
     * 
     * @param rawResponse Raw LLM text response
     * @return Cleaned JSON string
     */
    public String cleanJsonMarkdown(String rawResponse) {
        if (rawResponse == null || rawResponse.trim().isEmpty()) {
            throw new IncidentProcessingException("AI response is empty or null.");
        }

        String trimmed = rawResponse.trim();
        Matcher matcher = MARKDOWN_JSON_BLOCK_PATTERN.matcher(trimmed);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }

        // Fallback: Check if response contains starting { and ending }
        int firstBrace = trimmed.indexOf('{');
        int lastBrace = trimmed.lastIndexOf('}');
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            return trimmed.substring(firstBrace, lastBrace + 1).trim();
        }

        return trimmed;
    }

    /**
     * Converts cleaned JSON string into IncidentExtraction DTO.
     */
    public IncidentExtraction parseJsonToDto(String json) {
        try {
            return objectMapper.readValue(json, IncidentExtraction.class);
        } catch (Exception e) {
            log.error("[ETL_JSON_PARSE_ERROR] Failed to deserialize JSON into IncidentExtraction. JSON=[{}], Error=[{}]", json, e.getMessage());
            throw new IncidentProcessingException("Invalid JSON format produced by LLM: " + e.getMessage(), e);
        }
    }

    /**
     * Performs strict manual defensive validation on all extracted fields.
     */
    public void validateExtractionDefensively(IncidentExtraction dto) {
        if (dto == null) {
            throw new IncidentProcessingException("Extracted IncidentExtraction DTO is completely null.");
        }

        List<String> validationErrors = new ArrayList<>();

        // Validate Order Code (NOT NULL, Valid length & format)
        if (dto.orderCode() == null || dto.orderCode().trim().isEmpty()) {
            validationErrors.add("orderCode: Order code is missing or null.");
        } else if (!ORDER_CODE_PATTERN.matcher(dto.orderCode().trim()).matches()) {
            validationErrors.add("orderCode: Invalid order code format (actual: '" + dto.orderCode() + "').");
        }

        // Validate License Plate (NOT NULL, Valid Vietnam license plate format)
        if (dto.licensePlate() == null || dto.licensePlate().trim().isEmpty()) {
            validationErrors.add("licensePlate: Vehicle license plate is missing or null.");
        } else {
            String sanitizedPlate = dto.licensePlate().trim().toUpperCase().replaceAll("\\s", "");
            if (!LICENSE_PLATE_PATTERN.matcher(sanitizedPlate).matches()) {
                validationErrors.add("licensePlate: Invalid vehicle license plate format (actual: '" + dto.licensePlate() + "').");
            }
        }

        // Validate Incident Type
        if (dto.incidentType() == null || dto.incidentType().trim().isEmpty()) {
            validationErrors.add("incidentType: Incident type must be specified.");
        }

        // Validate Urgency / Severity enum
        if (dto.urgency() == null || dto.urgency().trim().isEmpty()) {
            validationErrors.add("urgency: Urgency level is required.");
        } else {
            IncidentUrgency parsedUrgency = IncidentUrgency.fromStringSafely(dto.urgency());
            if (parsedUrgency == null) {
                validationErrors.add("urgency: Unrecognized urgency level (actual: '" + dto.urgency() + "'). Must be LOW, MEDIUM, HIGH, or CRITICAL.");
            }
        }

        if (!validationErrors.isEmpty()) {
            throw new IncidentProcessingException("Defensive validation failed with " + validationErrors.size() + " error(s): " + String.join("; ", validationErrors), validationErrors);
        }
    }

    /**
     * Maps validated DTO to JPA Entity.
     */
    public IncidentReport mapToEntity(IncidentExtraction dto) {
        IncidentReport entity = new IncidentReport();
        entity.setOrderCode(dto.orderCode().trim().toUpperCase());
        entity.setLicensePlate(dto.licensePlate().trim().toUpperCase());
        entity.setIncidentType(dto.incidentType().trim().toUpperCase());
        entity.setUrgency(IncidentUrgency.fromStringSafely(dto.urgency()));
        entity.setDescription(dto.description() != null ? dto.description().trim() : "Báo cáo sự cố tự động từ tài xế.");
        entity.setLocation(dto.location() != null ? dto.location().trim() : "Chưa xác định");
        return entity;
    }
}
