package com.accident.system.dispatch;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.accident.system.entity.Accident;
import com.accident.system.entity.ServiceNeed;
import com.accident.system.enums.AccidentStatus;
import com.accident.system.enums.NeedStatus;
import com.accident.system.report.AccidentRepository;

@Service
public class StatusService {

    public enum Result { UPDATED, NOT_YOURS, BAD_STEP }

    private final ServiceNeedRepository needRepository;
    private final AccidentRepository accidentRepository;
    private final PublicAlertSender publicSender;

    public StatusService(ServiceNeedRepository needRepository,
                         AccidentRepository accidentRepository,
                         PublicAlertSender publicSender) {
        this.needRepository = needRepository;
        this.accidentRepository = accidentRepository;
        this.publicSender = publicSender;
    }

    @Transactional
    public Result update(Long accidentId, Long serviceId, NeedStatus newStatus) {
        // Only the service that accepted this accident can find its need here.
        ServiceNeed need = needRepository
                .findByAccidentIdAndAcceptedByServiceId(accidentId, serviceId)
                .orElse(null);
        if (need == null) {
            return Result.NOT_YOURS;
        }
        if (!isNextStep(need.getStatus(), newStatus)) {
            return Result.BAD_STEP;
        }

        LocalDateTime now = LocalDateTime.now();
        need.setStatus(newStatus);
        if (newStatus == NeedStatus.ARRIVED) {
            need.setArrivedAt(now);
        }
        if (newStatus == NeedStatus.DONE) {
            need.setDoneAt(now);
        }
        needRepository.save(need);

        publicSender.send(Map.of("event", "need_update", "id", accidentId,
            "serviceType", need.getServiceType(), "status", NeedStatus.DONE));

        if (newStatus == NeedStatus.DONE) {
            resolveAccidentIfAllDone(accidentId, now);
        }
        return Result.UPDATED;
    }

    // Static and simple, so it is easy to explain and test.
    static boolean isNextStep(NeedStatus current, NeedStatus next) {
        return (current == NeedStatus.ACCEPTED && next == NeedStatus.ON_THE_WAY)
                || (current == NeedStatus.ON_THE_WAY && next == NeedStatus.ARRIVED)
                || (current == NeedStatus.ARRIVED && next == NeedStatus.DONE);
    }

    private void resolveAccidentIfAllDone(Long accidentId, LocalDateTime now) {
        List<ServiceNeed> needs = needRepository.findByAccidentId(accidentId);
        boolean allDone = needs.stream().allMatch(n -> n.getStatus() == NeedStatus.DONE);
        if (!allDone) {
            return;
        }
        Accident accident = accidentRepository.findById(accidentId).orElse(null);
        if (accident != null) {
            accident.setStatus(AccidentStatus.RESOLVED);
            accident.setResolvedAt(now);
            accidentRepository.save(accident);
            publicSender.send(Map.of("event", "status_update", "id", accidentId,
                "status", AccidentStatus.RESOLVED));
        }
    }
}