package com.accident.system.report;

import com.accident.system.dispatch.DispatchService;
import com.accident.system.entity.Accident;
import com.accident.system.enums.NeedStatus;
import com.accident.system.firstaid.FirstAidService;
import com.accident.system.realtime.AlertService;
import com.accident.system.volunteer.VolunteerAlertService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;
import java.util.Map;

@Service
public class ReportSubmission {
    private final ReportService reports;
    private final DispatchService dispatch;
    private final FirstAidService firstAid;
    private final ApplicationEventPublisher events;
    private final VolunteerAlertService volunteers;
    private final AlertService alerts;

    public ReportSubmission(ReportService reports, DispatchService dispatch, FirstAidService firstAid,
            ApplicationEventPublisher events, VolunteerAlertService volunteers, AlertService alerts) {
        this.reports = reports;
        this.dispatch = dispatch;
        this.firstAid = firstAid;
        this.events = events;
        this.volunteers = volunteers;
        this.alerts = alerts;
    }

    record Submitted(Accident accident, List<PublicAccident.Need> needs) {}

    // The report, service needs and notification records must succeed together.
    @Transactional
    public CreateAccidentResponse submit(Long citizenId, CreateAccidentRequest request) {
        Accident saved = reports.saveReport(citizenId, request);
        var counts = dispatch.dispatch(saved);
        var guide = firstAid.get(saved.getType(), saved.getSeverity());
        var needs = counts.keySet().stream()
                .map(type -> new PublicAccident.Need(type, NeedStatus.WAITING)).toList();
        events.publishEvent(new Submitted(saved, needs));
        return new CreateAccidentResponse(saved.getId(), counts, guide);
    }

    // Only notify browsers once they can read the saved report. Never send the entity.
    @TransactionalEventListener
    public void notifyPublic(Submitted submitted) {
        var accident = submitted.accident();
        alerts.alertPublic(Map.of(
                "event", "new_accident", "id", accident.getId(),
                "type", accident.getType(), "severity", accident.getSeverity(),
                "latitude", accident.getLatitude(), "longitude", accident.getLongitude(),
                "status", accident.getStatus(), "confirmationCount", accident.getConfirmationCount(),
                "needs", submitted.needs(), "volunteersResponding", 0));
    }

    @TransactionalEventListener
    public void notifyVolunteers(Submitted submitted) {
        var accident = submitted.accident();
        volunteers.alertNearby(accident, accident.getReporterId());
    }
}
