package com.accident.system.dispatch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.accident.system.entity.Accident;
import com.accident.system.entity.EmergencyService;
import com.accident.system.entity.ServiceNeed;
import com.accident.system.enums.AccidentStatus;
import com.accident.system.enums.NeedStatus;
import com.accident.system.enums.ServiceType;
import com.accident.system.report.AccidentRepository;
import com.accident.system.repository.EmergencyServiceRepository;

class ServiceCaseServiceTest {

    private ServiceNeedRepository needRepository;
    private AccidentRepository accidentRepository;
    private EmergencyServiceRepository serviceRepository;
    private ServiceCaseService caseService;

    @BeforeEach
    void setUp() {
        needRepository = mock(ServiceNeedRepository.class);
        accidentRepository = mock(AccidentRepository.class);
        serviceRepository = mock(EmergencyServiceRepository.class);
        caseService = new ServiceCaseService(needRepository, accidentRepository, serviceRepository);

        EmergencyService ambulance = new EmergencyService();
        ambulance.setId(5L);
        ambulance.setType(ServiceType.AMBULANCE);
        ambulance.setLatitude(7.21);
        ambulance.setLongitude(79.84);
        when(serviceRepository.findById(5L)).thenReturn(Optional.of(ambulance));
    }

    private Accident accident(long id, double lat, AccidentStatus status) {
        Accident a = new Accident();
        a.setId(id);
        a.setLatitude(lat);
        a.setLongitude(79.84);
        a.setStatus(status);
        when(accidentRepository.findById(id)).thenReturn(Optional.of(a));
        return a;
    }

    private ServiceNeed need(long accidentId, NeedStatus status) {
        ServiceNeed n = new ServiceNeed();
        n.setAccidentId(accidentId);
        n.setServiceType(ServiceType.AMBULANCE);
        n.setStatus(status);
        return n;
    }

    @Test
    void pendingListsWaitingCasesNearestFirst() {
        accident(1L, 7.30, AccidentStatus.REPORTED);   // farther
        accident(2L, 7.22, AccidentStatus.REPORTED);   // nearer
        when(needRepository.findByServiceTypeAndStatus(ServiceType.AMBULANCE, NeedStatus.WAITING))
                .thenReturn(List.of(need(1L, NeedStatus.WAITING), need(2L, NeedStatus.WAITING)));

        List<ServiceCaseView> result = caseService.pending(5L);

        assertEquals(2, result.size());
        assertEquals(2L, result.get(0).accidentId());
    }

    @Test
    void pendingSkipsFalseAlarmsAndResolvedCases() {
        accident(1L, 7.22, AccidentStatus.FALSE_ALARM);
        accident(2L, 7.22, AccidentStatus.RESOLVED);
        when(needRepository.findByServiceTypeAndStatus(ServiceType.AMBULANCE, NeedStatus.WAITING))
                .thenReturn(List.of(need(1L, NeedStatus.WAITING), need(2L, NeedStatus.WAITING)));

        assertTrue(caseService.pending(5L).isEmpty());
    }

    @Test
    void historyListsWhatThisServiceAccepted() {
        accident(1L, 7.22, AccidentStatus.IN_PROGRESS);
        when(needRepository.findByAcceptedByServiceIdOrderByAcceptedAtDesc(5L))
                .thenReturn(List.of(need(1L, NeedStatus.ARRIVED)));

        List<ServiceCaseView> result = caseService.history(5L);

        assertEquals(1, result.size());
        assertEquals(NeedStatus.ARRIVED, result.get(0).status());
    }
}