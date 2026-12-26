package com.accident.system.dispatch;

import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.accident.system.entity.Accident;
import com.accident.system.entity.EmergencyService;
import com.accident.system.enums.AccidentStatus;
import com.accident.system.enums.NeedStatus;
import com.accident.system.report.AccidentRepository;
import com.accident.system.repository.EmergencyServiceRepository;

@Service
public class AcceptService {

    private final ServiceNeedRepository needRepository;
    private final EmergencyServiceRepository serviceRepository;
    private final AccidentRepository accidentRepository;
    private final PublicAlertSender publicSender;

    public AcceptService(ServiceNeedRepository needRepository,
                         EmergencyServiceRepository serviceRepository,
                         AccidentRepository accidentRepository,
                         PublicAlertSender publicSender) {
        this.needRepository = needRepository;
        this.serviceRepository = serviceRepository;
        this.accidentRepository = accidentRepository;
        this.publicSender = publicSender;
    }

    /** @return true if this service won the slot, false if it was taken or not needed */
    @Transactional
    public boolean accept(Long accidentId, Long serviceId) {
        EmergencyService service = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new IllegalArgumentException("Service not found"));

        // The service claims the need of ITS OWN type only.
        int changed = needRepository.claim(accidentId, service.getType(), serviceId,
                LocalDateTime.now(), NeedStatus.ACCEPTED, NeedStatus.WAITING);
        if (changed == 0) {
            return false;
        }

        // Accident rule: REPORTED becomes IN_PROGRESS once any need is accepted.
        Accident accident = accidentRepository.findById(accidentId).orElse(null);
        if (accident != null && accident.getStatus() == AccidentStatus.REPORTED) {
            accident.setStatus(AccidentStatus.IN_PROGRESS);
            accidentRepository.save(accident);
            publicSender.send(Map.of("event", "status_update", "id", accidentId,
            "status", AccidentStatus.IN_PROGRESS));
        }

        publicSender.send(Map.of("event", "need_update", "id", accidentId,
            "serviceType", service.getType(), "status", NeedStatus.ACCEPTED));

        return true;
    }
}