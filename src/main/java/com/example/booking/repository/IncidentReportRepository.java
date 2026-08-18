package com.example.booking.repository;

import com.example.booking.entity.IncidentReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IncidentReportRepository extends JpaRepository<IncidentReport, Long> {
    List<IncidentReport> findByOrderCode(String orderCode);
    List<IncidentReport> findByLicensePlate(String licensePlate);
}
