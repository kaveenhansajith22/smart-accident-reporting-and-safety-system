package com.accident.system.report;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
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

    public List<PublicAccident> activeReports() {

        var reports = new LinkedHashMap<Long, PublicAccident>();

        for (var row : repository.findActiveMapRows()) {

            Accident a = row.getAccident();

            var report = reports.computeIfAbsent(
                    a.getId(),
                    id -> new PublicAccident(
                            id,
                            a.getType(),
                            a.getSeverity(),
                            a.getLatitude(),
                            a.getLongitude(),
                            a.getStatus(),
                            a.getConfirmationCount(),
                            new ArrayList<>(),
                            row.getResponders()));

            if (row.getServiceType() != null) {

                report.needs().add(
                        new PublicAccident.Need(
                                row.getServiceType(),
                                row.getNeedStatus()));
            }
        }

        return List.copyOf(reports.values());

    }

    public List<MyReport> myReports(@NotNull Long reporterId) {

        return repository
                .findByReporterIdOrderByCreatedAtDescIdDesc(reporterId);
    }
}