package com.accident.system.dispatch;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import com.accident.system.entity.Accident;
import com.accident.system.entity.EmergencyService;
import com.accident.system.entity.ServiceNeed;
import com.accident.system.enums.AccidentStatus;
import com.accident.system.enums.NeedStatus;
import com.accident.system.report.AccidentRepository;
import com.accident.system.repository.EmergencyServiceRepository;

@Service
public class ServiceCaseService {

    private final ServiceNeedRepository needRepository;
    private final AccidentRepository accidentRepository;
    private final EmergencyServiceRepository serviceRepository;

    public ServiceCaseService(ServiceNeedRepository needRepository,
                              AccidentRepository accidentRepository,
                              EmergencyServiceRepository serviceRepository) {
        this.needRepository = needRepository;
        this.accidentRepository = accidentRepository;
        this.serviceRepository = serviceRepository;
    }

    // Waiting cases of my type, nearest first, so a reconnecting dashboard catches up.
    public List<ServiceCaseView> pending(Long serviceId) {
        EmergencyService me = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new IllegalArgumentException("Service not found"));

        List<ServiceCaseView> result = new ArrayList<>();
        for (ServiceNeed need : needRepository
                .findByServiceTypeAndStatus(me.getType(), NeedStatus.WAITING)) {
            Accident accident = accidentRepository.findById(need.getAccidentId()).orElse(null);
            // Skip cases an admin already closed as a false alarm or that are resolved.
            if (accident == null || isClosed(accident)) {
                continue;
            }
            result.add(toView(need, accident, me));
        }
        result.sort(Comparator.comparingDouble(ServiceCaseView::distanceKm));
        return result;
    }

    // Cases this service accepted, newest first.
    public List<ServiceCaseView> history(Long serviceId) {
        EmergencyService me = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new IllegalArgumentException("Service not found"));

        List<ServiceCaseView> result = new ArrayList<>();
        for (ServiceNeed need : needRepository
                .findByAcceptedByServiceIdOrderByAcceptedAtDesc(serviceId)) {
            Accident accident = accidentRepository.findById(need.getAccidentId()).orElse(null);
            if (accident != null) {
                result.add(toView(need, accident, me));
            }
        }
        return result;
    }

    private boolean isClosed(Accident accident) {
        return accident.getStatus() == AccidentStatus.FALSE_ALARM
                || accident.getStatus() == AccidentStatus.RESOLVED;
    }

    private ServiceCaseView toView(ServiceNeed need, Accident accident, EmergencyService me) {
        double km = DistanceUtil.distanceKm(me.getLatitude(), me.getLongitude(),
                accident.getLatitude(), accident.getLongitude());
        return new ServiceCaseView(accident.getId(), need.getServiceType(), need.getStatus(),
                accident.getType(), accident.getSeverity(), accident.isInjured(),
                accident.getDescription(), accident.getLatitude(), accident.getLongitude(),
                Math.round(km * 10.0) / 10.0, need.getAcceptedAt(), need.getDoneAt());
    }
}