package com.accident.system.dispatch;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.accident.system.dispatch.NearbyServiceFinder.ServiceDistance;
import com.accident.system.entity.Accident;
import com.accident.system.entity.Notification;
import com.accident.system.entity.ServiceNeed;
import com.accident.system.enums.NeedStatus;
import com.accident.system.enums.ServiceType;
import com.accident.system.report.AccidentRepository;

@Service
public class DispatchServiceImpl implements DispatchService {

    private final NearbyServiceFinder finder;
    private final ServiceNeedRepository needRepository;
    private final NotificationRepository notificationRepository;
    private final ServiceAlertSender alertSender;
    private final AccidentRepository accidentRepository;

    // Spring passes all four in (dependency injection).
        public DispatchServiceImpl(NearbyServiceFinder finder,
                               ServiceNeedRepository needRepository,
                               NotificationRepository notificationRepository,
                               ServiceAlertSender alertSender,
                               AccidentRepository accidentRepository) {
        this.finder = finder;
        this.needRepository = needRepository;
        this.notificationRepository = notificationRepository;
        this.alertSender = alertSender;
        this.accidentRepository = accidentRepository;
    }

    // @Transactional: if something fails halfway, the saved rows are rolled back,
    // so we never keep a ServiceNeed that nobody was told about.
    @Override
    @Transactional
    public Map<ServiceType, Integer> dispatch(Accident accident) {
        Set<ServiceType> needed = DispatchRules.neededServices(
                accident.getType(), accident.getSeverity(), accident.isInjured());

        Map<ServiceType, Integer> alertedPerType = new EnumMap<>(ServiceType.class);

        for (ServiceType type : needed) {
            saveNeed(accident, type);

            List<ServiceDistance> nearest = finder.findNearest(
                    type, accident.getLatitude(), accident.getLongitude());

            for (ServiceDistance candidate : nearest) {
                Long serviceId = candidate.service().getId();
                alertSender.alert(serviceId, buildPayload(accident, type, candidate.distanceKm()));
                logNotification(serviceId, accident.getId());
            }
            alertedPerType.put(type, nearest.size());
        }
        return alertedPerType;
    }

        @Override
    @Transactional
    public void escalate(Long accidentId) {
        Accident accident = accidentRepository.findById(accidentId).orElse(null);
        if (accident == null) {
            return;
        }

        // Everyone already alerted for this accident (we only know them by service id).
        Set<Long> alreadyAlerted = new HashSet<>();
        for (Notification n : notificationRepository.findByAccidentId(accidentId)) {
            alreadyAlerted.add(n.getServiceId());
        }

        for (ServiceNeed need : needRepository.findByAccidentId(accidentId)) {
            // Only needs nobody has accepted.
            if (need.getStatus() != NeedStatus.WAITING) {
                continue;
            }
            List<ServiceDistance> wider = finder.findWider(need.getServiceType(),
                    accident.getLatitude(), accident.getLongitude(), alreadyAlerted);
            for (ServiceDistance candidate : wider) {
                Long serviceId = candidate.service().getId();
                alertSender.alert(serviceId,
                        buildPayload(accident, need.getServiceType(), candidate.distanceKm()));
                logNotification(serviceId, accidentId);
                alreadyAlerted.add(serviceId);
            }
        }
    }

    private void saveNeed(Accident accident, ServiceType type) {
        ServiceNeed need = new ServiceNeed();
        need.setAccidentId(accident.getId());
        need.setServiceType(type);
        need.setStatus(NeedStatus.WAITING);
        need.setCreatedAt(LocalDateTime.now());
        needRepository.save(need);
    }

    private void logNotification(Long serviceId, Long accidentId) {
        Notification log = new Notification();
        log.setServiceId(serviceId);
        log.setAccidentId(accidentId);
        // Record the intended channel at dispatch time, not a delivery receipt.
        log.setChannel(alertSender.isOnline(serviceId) ? Notification.Channel.WEBSOCKET : Notification.Channel.SMS);
        log.setRead(false);
        log.setCreatedAt(LocalDateTime.now());
        notificationRepository.save(log);
    }

    // Fields follow the "new_accident" message for /ws/service in section 8.
    private Map<String, Object> buildPayload(Accident accident, ServiceType type, double distanceKm) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("event", "new_accident");
        payload.put("id", accident.getId());
        payload.put("type", accident.getType());
        payload.put("severity", accident.getSeverity());
        payload.put("injured", accident.isInjured());
        payload.put("description", accident.getDescription());
        payload.put("latitude", accident.getLatitude());
        payload.put("longitude", accident.getLongitude());
        payload.put("serviceNeeded", type);
        payload.put("distanceKm", Math.round(distanceKm * 10.0) / 10.0);
        return payload;
    }
}
