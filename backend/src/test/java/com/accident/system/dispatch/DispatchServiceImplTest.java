package com.accident.system.dispatch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anySet;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.accident.system.dispatch.NearbyServiceFinder.ServiceDistance;
import com.accident.system.entity.Accident;
import com.accident.system.entity.EmergencyService;
import com.accident.system.entity.Notification;
import com.accident.system.entity.ServiceNeed;
import com.accident.system.enums.AccidentType;
import com.accident.system.enums.ServiceType;
import com.accident.system.enums.Severity;
import com.accident.system.report.AccidentRepository;

class DispatchServiceImplTest {

    private NearbyServiceFinder finder;
    private ServiceNeedRepository needRepository;
    private NotificationRepository notificationRepository;
    private ServiceAlertSender alertSender;
    private AccidentRepository accidentRepository;
    private DispatchServiceImpl dispatchService;
    

    @BeforeEach
    void setUp() {
        // Fakes: no database, no Spring.
        finder = mock(NearbyServiceFinder.class);
        needRepository = mock(ServiceNeedRepository.class);
        notificationRepository = mock(NotificationRepository.class);
        alertSender = mock(ServiceAlertSender.class);
        accidentRepository = mock(AccidentRepository.class);
        dispatchService = new DispatchServiceImpl(
                finder, needRepository, notificationRepository, alertSender, accidentRepository);
    }

    private Accident accident(AccidentType type, Severity severity, boolean injured) {
        Accident a = new Accident();
        a.setId(1L);
        a.setType(type);
        a.setSeverity(severity);
        a.setInjured(injured);
        a.setLatitude(6.9344);
        a.setLongitude(79.8428);
        return a;
    }

    private ServiceDistance nearby(long id, double km) {
        EmergencyService s = new EmergencyService();
        s.setId(id);
        return new ServiceDistance(s, km);
    }

    @Test
    void minorCollisionCreatesOnePoliceNeedAndAlertsNearestPolice() {
        when(finder.findNearest(eq(ServiceType.POLICE), anyDouble(), anyDouble()))
                .thenReturn(List.of(nearby(10, 1.2), nearby(11, 2.5)));

        Map<ServiceType, Integer> result = dispatchService.dispatch(
                accident(AccidentType.COLLISION, Severity.MINOR, false));

        assertEquals(1, result.size());
        assertEquals(2, result.get(ServiceType.POLICE));
        verify(needRepository, times(1)).save(any(ServiceNeed.class));
        verify(alertSender).alert(eq(10L), any());
        verify(alertSender).alert(eq(11L), any());
        verify(notificationRepository, times(2)).save(any(Notification.class));
    }

    @Test
    void injuredRolloverCreatesThreeNeeds() {
        when(finder.findNearest(any(), anyDouble(), anyDouble()))
                .thenReturn(List.of(nearby(10, 1.0)));

        Map<ServiceType, Integer> result = dispatchService.dispatch(
                accident(AccidentType.ROLLOVER, Severity.MINOR, true));

        assertEquals(3, result.size());
        verify(needRepository, times(3)).save(any(ServiceNeed.class));
    }

    @Test
    void needIsStillSavedWhenNobodyIsNearby() {
        when(finder.findNearest(any(), anyDouble(), anyDouble()))
                .thenReturn(List.of());

        Map<ServiceType, Integer> result = dispatchService.dispatch(
                accident(AccidentType.COLLISION, Severity.MINOR, false));

        assertEquals(0, result.get(ServiceType.POLICE));
        verify(needRepository, times(1)).save(any(ServiceNeed.class));
        verify(alertSender, never()).alert(any(), any());
        verify(notificationRepository, never()).save(any(Notification.class));
    }

        @Test
    void escalateAlertsNewServicesForWaitingNeedsOnly() {
        Accident a = accident(AccidentType.COLLISION, Severity.MINOR, false);
        when(accidentRepository.findById(1L)).thenReturn(java.util.Optional.of(a));

        ServiceNeed waiting = new ServiceNeed();
        waiting.setServiceType(ServiceType.POLICE);
        waiting.setStatus(com.accident.system.enums.NeedStatus.WAITING);
        ServiceNeed taken = new ServiceNeed();
        taken.setServiceType(ServiceType.AMBULANCE);
        taken.setStatus(com.accident.system.enums.NeedStatus.ACCEPTED);
        when(needRepository.findByAccidentId(1L)).thenReturn(List.of(waiting, taken));
        when(notificationRepository.findByAccidentId(1L)).thenReturn(List.of());
        when(finder.findWider(eq(ServiceType.POLICE), anyDouble(), anyDouble(), anySet()))
                .thenReturn(List.of(nearby(20, 30.0)));

        dispatchService.escalate(1L);

        verify(alertSender).alert(eq(20L), any());
        verify(finder, never()).findWider(eq(ServiceType.AMBULANCE), anyDouble(), anyDouble(), anySet());
    }

        @Test
    void alertPayloadCarriesTheRealAccidentValues() {
        when(finder.findNearest(eq(ServiceType.POLICE), anyDouble(), anyDouble()))
                .thenReturn(List.of(nearby(10, 1.26)));

        dispatchService.dispatch(accident(AccidentType.COLLISION, Severity.MINOR, false));

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(alertSender).alert(eq(10L), captor.capture());

        Map<?, ?> payload = (Map<?, ?>) captor.getValue();
        assertEquals("new_accident", payload.get("event"));
        assertEquals(1L, payload.get("id"));
        assertEquals(AccidentType.COLLISION, payload.get("type"));
        assertEquals(Severity.MINOR, payload.get("severity"));
        assertEquals(false, payload.get("injured"));
        assertEquals(ServiceType.POLICE, payload.get("serviceNeeded"));
        assertEquals(1.3, payload.get("distanceKm"));   // 1.26 rounded to one decimal
    }
}
