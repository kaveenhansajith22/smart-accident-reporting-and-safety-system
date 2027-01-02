package com.accident.system.dispatch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.accident.system.entity.Accident;
import com.accident.system.entity.ServiceNeed;
import com.accident.system.enums.AccidentStatus;
import com.accident.system.enums.NeedStatus;
import com.accident.system.enums.ServiceType;
import com.accident.system.report.AccidentRepository;

class StatusServiceTest {

    private ServiceNeedRepository needRepository;
    private AccidentRepository accidentRepository;
    private StatusService statusService;
    private PublicAlertSender publicSender;

    @BeforeEach
    void setUp() {
        needRepository = mock(ServiceNeedRepository.class);
        accidentRepository = mock(AccidentRepository.class);
        publicSender = mock(PublicAlertSender.class);
        statusService = new StatusService(needRepository, accidentRepository, publicSender);
    }

    private ServiceNeed need(NeedStatus status) {
        ServiceNeed n = new ServiceNeed();
        n.setStatus(status);
        n.setServiceType(ServiceType.AMBULANCE);   // the public message needs a type
        return n;
    }

    private void serviceOwns(ServiceNeed need) {
        when(needRepository.findByAccidentIdAndAcceptedByServiceId(1L, 5L))
                .thenReturn(Optional.of(need));
    }

    @Test
    void otherServiceCannotUpdate() {
        when(needRepository.findByAccidentIdAndAcceptedByServiceId(1L, 9L))
                .thenReturn(Optional.empty());

        assertEquals(StatusService.Result.NOT_YOURS,
                statusService.update(1L, 9L, NeedStatus.ON_THE_WAY));
        verify(needRepository, never()).save(any());
    }

    @Test
    void skippingAStepIsRefused() {
        serviceOwns(need(NeedStatus.ACCEPTED));

        assertEquals(StatusService.Result.BAD_STEP,
                statusService.update(1L, 5L, NeedStatus.ARRIVED));
        verify(needRepository, never()).save(any());
    }

    @Test
    void acceptedCanGoOnTheWay() {
        ServiceNeed n = need(NeedStatus.ACCEPTED);
        serviceOwns(n);

        assertEquals(StatusService.Result.UPDATED,
                statusService.update(1L, 5L, NeedStatus.ON_THE_WAY));
        assertEquals(NeedStatus.ON_THE_WAY, n.getStatus());
    }

    @Test
    void arrivingRecordsTheTime() {
        ServiceNeed n = need(NeedStatus.ON_THE_WAY);
        serviceOwns(n);

        statusService.update(1L, 5L, NeedStatus.ARRIVED);

        assertNotNull(n.getArrivedAt());
    }

    @Test
    void lastNeedDoneResolvesTheAccident() {
        ServiceNeed n = need(NeedStatus.ARRIVED);
        serviceOwns(n);
        when(needRepository.findByAccidentId(1L)).thenReturn(List.of(n));
        Accident accident = new Accident();
        accident.setStatus(AccidentStatus.IN_PROGRESS);
        when(accidentRepository.findById(1L)).thenReturn(Optional.of(accident));

        statusService.update(1L, 5L, NeedStatus.DONE);

        assertEquals(AccidentStatus.RESOLVED, accident.getStatus());
        assertNotNull(accident.getResolvedAt());
    }

    @Test
    void accidentStaysOpenWhileAnotherNeedIsNotDone() {
        ServiceNeed mine = need(NeedStatus.ARRIVED);
        serviceOwns(mine);
        when(needRepository.findByAccidentId(1L))
                .thenReturn(List.of(mine, need(NeedStatus.WAITING)));

        statusService.update(1L, 5L, NeedStatus.DONE);

        verify(accidentRepository, never()).save(any());
    }

    @Test
    void successfulUpdateSendsPublicNeedUpdate() {
        serviceOwns(need(NeedStatus.ACCEPTED));

        statusService.update(1L, 5L, NeedStatus.ON_THE_WAY);

        verify(publicSender).send(any());
    }

        @Test
    void publicMessageCarriesTheNewStatusNotDone() {
        serviceOwns(need(NeedStatus.ACCEPTED));

        statusService.update(1L, 5L, NeedStatus.ON_THE_WAY);

        verify(publicSender).send(argThat(m -> m instanceof java.util.Map<?, ?> map
                && "need_update".equals(map.get("event"))
                && NeedStatus.ON_THE_WAY.equals(map.get("status"))));
    }
}