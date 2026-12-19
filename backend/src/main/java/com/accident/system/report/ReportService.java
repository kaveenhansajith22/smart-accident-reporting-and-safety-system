package com.accident.system.report;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import com.accident.system.dispatch.DistanceUtil;
import com.accident.system.entity.Accident;
import com.accident.system.entity.AccidentConfirmation;
import com.accident.system.enums.AccidentStatus;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
@Validated
public class ReportService {

    private static final int DUPLICATE_MINUTES = 10;
    private static final int DUPLICATE_METERS = 100;

    private final AccidentRepository repository;
    private final AccidentConfirmationRepository confirmations;

    public ReportService(AccidentRepository repository, AccidentConfirmationRepository confirmations) {
        this.repository = repository;
        this.confirmations = confirmations;
    }

    @Transactional(readOnly = true)
    public Optional<DuplicateWarning> findPossibleDuplicate(Long citizenId, CreateAccidentRequest request) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        var recent = repository.findRecentActive(now.minusMinutes(DUPLICATE_MINUTES), now);

        Accident nearest = null;
        double nearestMeters = Double.POSITIVE_INFINITY;
        for (Accident accident : recent) {
            double meters = 1000 * DistanceUtil.distanceKm(
                    request.latitude().doubleValue(), request.longitude().doubleValue(),
                    accident.getLatitude(), accident.getLongitude());

            // Compare before rounding. Equal distances keep the newest report.
            if (meters <= DUPLICATE_METERS && meters < nearestMeters) {
                nearest = accident;
                nearestMeters = meters;
            }
        }

        if (nearest == null) {
            return Optional.empty();
        }

        boolean canConfirm = !citizenId.equals(nearest.getReporterId())
                && !confirmations.existsByAccidentIdAndUserId(nearest.getId(), citizenId);
        return Optional.of(new DuplicateWarning(
                "An accident was reported nearby. Is this the same accident?",
                nearest.getId(), nearest.getType(), Math.round(nearestMeters), canConfirm));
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

    @Transactional
    public int confirm(@NotNull Long accidentId, @NotNull Long citizenId) {
        Accident accident = repository.findForUpdate(accidentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Accident not found"));

        if (accident.getStatus() != AccidentStatus.REPORTED
                && accident.getStatus() != AccidentStatus.IN_PROGRESS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only active accidents can be confirmed");
        }

        // The original reporter is already included in the initial count of one.
        if (citizenId.equals(accident.getReporterId())
                || confirmations.existsByAccidentIdAndUserId(accidentId, citizenId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already confirmed this accident");
        }

        AccidentConfirmation confirmation = new AccidentConfirmation();
        confirmation.setAccidentId(accidentId);
        confirmation.setUserId(citizenId);
        confirmation.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC));
        confirmations.save(confirmation);

        // JPA saves this change together with the confirmation when the transaction commits.
        accident.setConfirmationCount(accident.getConfirmationCount() + 1);
        return accident.getConfirmationCount();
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