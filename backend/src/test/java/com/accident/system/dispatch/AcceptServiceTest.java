package com.accident.system.dispatch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.times;

import java.util.Optional;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.accident.system.entity.Accident;
import com.accident.system.entity.EmergencyService;
import com.accident.system.enums.AccidentStatus;
import com.accident.system.enums.NeedStatus;
import com.accident.system.enums.ServiceType;
import com.accident.system.report.AccidentRepository;
import com.accident.system.repository.EmergencyServiceRepository;

class AcceptServiceTest {

    private ServiceNeedRepository needRepository;
    private EmergencyServiceRepository serviceRepository;
    private AccidentRepository accidentRepository;
    private AcceptService acceptService;
    private PublicAlertSender publicSender;

    @BeforeEach
    void setUp() {
        needRepository = mock(ServiceNeedRepository.class);
        serviceRepository = mock(EmergencyServiceRepository.class);
        accidentRepository = mock(AccidentRepository.class);
        publicSender = mock(PublicAlertSender.class);
        acceptService = new AcceptService(needRepository, serviceRepository,
                accidentRepository, publicSender);

        // Service 5 is an ambulance unit.
        EmergencyService ambulance = new EmergencyService();
        ambulance.setId(5L);
        ambulance.setType(ServiceType.AMBULANCE);
        when(serviceRepository.findById(5L)).thenReturn(Optional.of(ambulance));
    }

    @Test
    void firstServiceWinsWhenOneRowChanges() {
        when(needRepository.claim(eq(1L), eq(ServiceType.AMBULANCE), eq(5L), any(),
                eq(NeedStatus.ACCEPTED), eq(NeedStatus.WAITING))).thenReturn(1);
        when(accidentRepository.findById(1L)).thenReturn(Optional.of(new Accident()));

        assertTrue(acceptService.accept(1L, 5L));
    }

    @Test
    void secondServiceLosesWhenZeroRowsChange() {
        when(needRepository.claim(any(), any(), any(), any(), any(), any())).thenReturn(0);

        assertFalse(acceptService.accept(1L, 5L));
        // A loser must not touch the accident.
        verify(accidentRepository, never()).save(any());
    }

    @Test
    void winningMovesAccidentFromReportedToInProgress() {
        Accident accident = new Accident(); // status starts as REPORTED
        when(needRepository.claim(any(), any(), any(), any(), any(), any())).thenReturn(1);
        when(accidentRepository.findById(1L)).thenReturn(Optional.of(accident));

        acceptService.accept(1L, 5L);

        assertEquals(AccidentStatus.IN_PROGRESS, accident.getStatus());
        verify(accidentRepository).save(accident);
    }

    @Test
    void unknownServiceIsRejected() {
        when(serviceRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> acceptService.accept(1L, 99L));
    }

    @Test
    void winnerSendsPublicNeedUpdateAndLoserSendsNothing() {
        when(needRepository.claim(any(), any(), any(), any(), any(), any())).thenReturn(1, 0);
        when(accidentRepository.findById(1L)).thenReturn(Optional.of(new Accident()));

        acceptService.accept(1L, 5L);   // wins
        acceptService.accept(1L, 5L);   // loses

        verify(publicSender, times(1)).send(argThat(m -> m instanceof java.util.Map<?, ?> map
                && "need_update".equals(map.get("event"))));
    }

        @Test
    void publicMessagesCarryTheRealValues() {
        when(needRepository.claim(any(), any(), any(), any(), any(), any())).thenReturn(1);
        when(accidentRepository.findById(1L)).thenReturn(Optional.of(new Accident()));

        acceptService.accept(1L, 5L);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(publicSender, org.mockito.Mockito.times(2)).send(captor.capture());

        // Order in AcceptService: the accident status change is sent first, then the need update
        Map<?, ?> statusUpdate = (Map<?, ?>) captor.getAllValues().get(0);
        assertEquals("status_update", statusUpdate.get("event"));
        assertEquals(AccidentStatus.IN_PROGRESS, statusUpdate.get("status"));

        Map<?, ?> needUpdate = (Map<?, ?>) captor.getAllValues().get(1);
        assertEquals("need_update", needUpdate.get("event"));
        assertEquals(1L, needUpdate.get("id"));
        assertEquals(ServiceType.AMBULANCE, needUpdate.get("serviceType"));
        assertEquals(NeedStatus.ACCEPTED, needUpdate.get("status"));
    }
}
