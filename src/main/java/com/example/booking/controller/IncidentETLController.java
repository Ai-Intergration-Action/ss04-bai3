package com.example.booking.controller;

import com.example.booking.entity.IncidentReport;
import com.example.booking.service.IncidentETLService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/incident")
public class IncidentETLController {

    private final IncidentETLService etlService;

    public IncidentETLController(IncidentETLService etlService) {
        this.etlService = etlService;
    }

    @PostMapping("/process-report")
    public ResponseEntity<IncidentReport> processIncidentReport(@RequestBody Map<String, String> payload) {
        String rawMessage = payload.get("rawMessage");
        IncidentReport savedReport = etlService.processReport(rawMessage);
        return ResponseEntity.ok(savedReport);
    }
}
