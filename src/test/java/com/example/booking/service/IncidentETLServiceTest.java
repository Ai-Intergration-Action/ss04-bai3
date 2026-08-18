package com.example.booking.service;

import com.example.booking.dto.IncidentExtraction;
import com.example.booking.entity.IncidentReport;
import com.example.booking.entity.IncidentUrgency;
import com.example.booking.exception.IncidentProcessingException;
import com.example.booking.repository.IncidentReportRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.model.ChatModel;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class IncidentETLServiceTest {

    @Mock
    private ChatModel chatModel;

    @Mock
    private IncidentReportRepository repository;

    private IncidentETLService service;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        service = new IncidentETLService(chatModel, repository, objectMapper);
    }

    @Test
    @DisplayName("Should successfully strip markdown code block wrapping from AI output")
    void cleanJsonMarkdown_WithMarkdownWrap_CleansSuccessfully() {
        String aiResponseWithMarkdown = """
                ```json
                {
                  "orderCode": "ORD-20260818-01",
                  "licensePlate": "51C-123.45",
                  "incidentType": "ENGINE_BREAKDOWN",
                  "urgency": "HIGH",
                  "description": "Hong dong co",
                  "location": "Cao toc Long Thanh"
                }
                ```
                """;

        String cleaned = service.cleanJsonMarkdown(aiResponseWithMarkdown);

        assertTrue(cleaned.startsWith("{"));
        assertTrue(cleaned.endsWith("}"));
        assertFalse(cleaned.contains("```"));
    }

    @Test
    @DisplayName("Should pass defensive validation for valid IncidentExtraction DTO")
    void validateExtractionDefensively_ValidDto_Success() {
        IncidentExtraction validDto = new IncidentExtraction(
                "ORD-998877",
                "29A-123.45",
                "TRAFFIC_ACCIDENT",
                "CRITICAL",
                "Va cham tai nga tu",
                "Ha Noi"
        );

        assertDoesNotThrow(() -> service.validateExtractionDefensively(validDto));
    }

    @Test
    @DisplayName("Should throw IncidentProcessingException when orderCode is missing or plate format is invalid")
    void validateExtractionDefensively_InvalidDto_ThrowsException() {
        IncidentExtraction invalidDto = new IncidentExtraction(
                null, // Missing orderCode
                "INVALID_PLATE", // Invalid license plate
                "TIRE_PUNCTURE",
                "SUPER_DANGEROUS", // Invalid urgency enum
                "No lop",
                "Hai Phong"
        );

        IncidentProcessingException exception = assertThrows(
                IncidentProcessingException.class,
                () -> service.validateExtractionDefensively(invalidDto)
        );

        assertNotNull(exception.getErrors());
        assertTrue(exception.getErrors().size() >= 3);
        assertTrue(exception.getErrors().stream().anyMatch(e -> e.contains("orderCode")));
        assertTrue(exception.getErrors().stream().anyMatch(e -> e.contains("licensePlate")));
        assertTrue(exception.getErrors().stream().anyMatch(e -> e.contains("urgency")));
    }

    @Test
    @DisplayName("Should map validated DTO correctly to IncidentReport JPA entity")
    void mapToEntity_ValidDto_CorrectMapping() {
        IncidentExtraction validDto = new IncidentExtraction(
                "ORD-123456",
                "60A-888.88",
                "CARGO_DAMAGE",
                "MEDIUM",
                "Rach bao bi",
                "Binh Duong"
        );

        IncidentReport entity = service.mapToEntity(validDto);

        assertEquals("ORD-123456", entity.getOrderCode());
        assertEquals("60A-888.88", entity.getLicensePlate());
        assertEquals("CARGO_DAMAGE", entity.getIncidentType());
        assertEquals(IncidentUrgency.MEDIUM, entity.getUrgency());
    }
}
