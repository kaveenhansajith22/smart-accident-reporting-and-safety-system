package com.accident.system.report;

import com.accident.system.entity.Accident;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
@Validated
public class ReportService {

    private final AccidentRepository repository;

    public ReportService(AccidentRepository repository) {
        this.repository = repository;
    }

    public Accident saveReport(@NotNull Long reporterId,
            @NotNull @Valid CreateAccidentRequest request) {

        Accident accident = new Accident();

        accident.setReporterId(reporterId);
        accident.setType(request.type());
        accident.setSeverity(request.severity());
        accident.setInjured(request.injured());
        accident.setDescription(request.description());
        accident.setLatitude(request.latitude().doubleValue());
        accident.setLongitude(request.longitude().doubleValue());
        accident.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC));

        return repository.save(accident);
    }
}